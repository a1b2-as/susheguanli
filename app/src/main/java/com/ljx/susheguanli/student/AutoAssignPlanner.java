package com.ljx.susheguanli.student;

import com.ljx.susheguanli.data.entity.Dorm;
import com.ljx.susheguanli.data.entity.Gender;
import com.ljx.susheguanli.data.entity.Student;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 一键自动分配宿舍的贪心算法（同性别 + 同班级优先）。纯 Java，方便写单元测试。
 */
public final class AutoAssignPlanner {

    public static final class Assignment {
        public final long studentId;
        public final String studentNo;
        public final String studentName;
        public final String gender;
        public final String className;
        public final long dormId;
        public final String dormName;
        public final int bedNo;

        Assignment(Student student, Dorm dorm, int bedNo) {
            this.studentId = student.id;
            this.studentNo = student.studentNo;
            this.studentName = student.name;
            this.gender = student.gender;
            this.className = student.className;
            this.dormId = dorm.id;
            this.dormName = dorm.displayName();
            this.bedNo = bedNo;
        }
    }

    public static final class Plan {
        public final List<Assignment> assignments;
        public final int maleUnassigned;
        public final int femaleUnassigned;
        public final int maleAssigned;
        public final int femaleAssigned;
        public final int maleShortage;
        public final int femaleShortage;

        Plan(List<Assignment> assignments,
             int maleUnassigned, int femaleUnassigned,
             int maleAssigned, int femaleAssigned,
             int maleShortage, int femaleShortage) {
            this.assignments = assignments;
            this.maleUnassigned = maleUnassigned;
            this.femaleUnassigned = femaleUnassigned;
            this.maleAssigned = maleAssigned;
            this.femaleAssigned = femaleAssigned;
            this.maleShortage = maleShortage;
            this.femaleShortage = femaleShortage;
        }

        public int totalUnassigned() {
            return maleUnassigned + femaleUnassigned;
        }

        public int assignedCount() {
            return assignments.size();
        }

        public int shortageCount() {
            return maleShortage + femaleShortage;
        }
    }

    private static final class DormSlot {
        final Dorm dorm;
        final List<Integer> freeBeds = new ArrayList<>();
        final Map<String, Integer> classCounts = new HashMap<>();
        int occupiedCount;

        DormSlot(Dorm dorm, Set<Integer> occupiedBeds, Map<String, Integer> initialClassCounts) {
            this.dorm = dorm;
            this.occupiedCount = occupiedBeds.size();
            for (int bed = 1; bed <= dorm.capacity; bed++) {
                if (!occupiedBeds.contains(bed)) {
                    freeBeds.add(bed);
                }
            }
            if (initialClassCounts != null) {
                this.classCounts.putAll(initialClassCounts);
            }
        }

        int sameClassCount(String key) {
            if (key.isEmpty()) {
                return 0;
            }
            Integer count = classCounts.get(key);
            return count == null ? 0 : count;
        }

        boolean isEmpty() {
            return occupiedCount == 0;
        }

        int assignNextBed(String classKey) {
            int bed = freeBeds.remove(0);
            occupiedCount++;
            if (!classKey.isEmpty()) {
                classCounts.put(classKey, sameClassCount(classKey) + 1);
            }
            return bed;
        }
    }

    private AutoAssignPlanner() {
    }

    /**
     * 计算所有未分配学生的分配方案，不修改传入实体对象。
     */
    public static Plan plan(List<Dorm> allDorms, List<Student> allStudents) {
        Map<Long, Set<Integer>> occupiedByDorm = new HashMap<>();
        Map<Long, Map<String, Integer>> classesByDorm = new HashMap<>();
        List<Student> maleUnassigned = new ArrayList<>();
        List<Student> femaleUnassigned = new ArrayList<>();

        for (Student s : allStudents) {
            if (s.isArchived()) {
                continue;
            }
            if (s.isCheckedIn()) {
                if (s.bedNo != null) {
                    occupiedByDorm.computeIfAbsent(s.dormId, k -> new HashSet<>()).add(s.bedNo);
                }
                String cls = normalizeClass(s.className);
                if (!cls.isEmpty()) {
                    Map<String, Integer> counts = classesByDorm.computeIfAbsent(s.dormId, k -> new HashMap<>());
                    Integer prev = counts.get(cls);
                    counts.put(cls, prev == null ? 1 : prev + 1);
                }
            } else if (Gender.FEMALE.equals(s.gender)) {
                femaleUnassigned.add(s);
            } else {
                maleUnassigned.add(s);
            }
        }

        List<DormSlot> maleSlots = buildSlots(allDorms, Gender.MALE, occupiedByDorm, classesByDorm);
        List<DormSlot> femaleSlots = buildSlots(allDorms, Gender.FEMALE, occupiedByDorm, classesByDorm);

        List<Assignment> assignments = new ArrayList<>();
        int maleAssigned = assignGender(maleUnassigned, maleSlots, assignments);
        int femaleAssigned = assignGender(femaleUnassigned, femaleSlots, assignments);

        return new Plan(
                assignments,
                maleUnassigned.size(),
                femaleUnassigned.size(),
                maleAssigned,
                femaleAssigned,
                maleUnassigned.size() - maleAssigned,
                femaleUnassigned.size() - femaleAssigned);
    }

    private static List<DormSlot> buildSlots(List<Dorm> dorms, String gender,
                                             Map<Long, Set<Integer>> occupiedByDorm,
                                             Map<Long, Map<String, Integer>> classesByDorm) {
        List<Dorm> matched = new ArrayList<>();
        for (Dorm d : dorms) {
            if (gender.equals(d.gender) && d.isAvailableForAssign()) {
                matched.add(d);
            }
        }
        matched.sort(Comparator.comparing((Dorm d) -> d.building).thenComparing(d -> d.roomNo));

        List<DormSlot> slots = new ArrayList<>();
        for (Dorm d : matched) {
            Set<Integer> occupied = occupiedByDorm.get(d.id);
            DormSlot slot = new DormSlot(
                    d,
                    occupied == null ? new HashSet<>() : occupied,
                    classesByDorm.get(d.id));
            if (!slot.freeBeds.isEmpty()) {
                slots.add(slot);
            }
        }
        return slots;
    }

    private static int assignGender(List<Student> students, List<DormSlot> slots, List<Assignment> out) {
        if (students.isEmpty() || slots.isEmpty()) {
            return 0;
        }
        // 按班级分组：有班级的优先，人数多的班级优先（更容易整班入住同一间空寝）
        Map<String, List<Student>> groups = new LinkedHashMap<>();
        for (Student s : students) {
            String key = normalizeClass(s.className);
            groups.computeIfAbsent(key, k -> new ArrayList<>()).add(s);
        }
        List<Map.Entry<String, List<Student>>> orderedGroups = new ArrayList<>(groups.entrySet());
        for (Map.Entry<String, List<Student>> entry : orderedGroups) {
            entry.getValue().sort(Comparator.comparing(s -> s.studentNo));
        }
        orderedGroups.sort((a, b) -> {
            boolean aEmpty = a.getKey().isEmpty();
            boolean bEmpty = b.getKey().isEmpty();
            if (aEmpty != bEmpty) {
                return aEmpty ? 1 : -1;
            }
            int sizeCmp = Integer.compare(b.getValue().size(), a.getValue().size());
            if (sizeCmp != 0) {
                return sizeCmp;
            }
            return a.getKey().compareTo(b.getKey());
        });

        int assignedCount = 0;
        for (Map.Entry<String, List<Student>> entry : orderedGroups) {
            String classKey = entry.getKey();
            List<Student> group = entry.getValue();
            int remaining = group.size();
            for (Student student : group) {
                DormSlot best = pickBestSlot(slots, classKey, remaining);
                if (best == null) {
                    return assignedCount;
                }
                int bedNo = best.assignNextBed(classKey);
                out.add(new Assignment(student, best.dorm, bedNo));
                assignedCount++;
                remaining--;
            }
        }
        return assignedCount;
    }

    /**
     * 贪心选房规则：
     * 1. 若已有空床的宿舍里已经住着同班同学，优先选同班人数最多的（同数选剩余空床少的先住满）；
     * 2. 否则优先选空宿舍（优先挑空床够容纳剩余同班人数的，或空床最多的）；
     * 3. 最后从剩余空床最多的宿舍里按楼栋/房号顺序挑。
     */
    private static DormSlot pickBestSlot(List<DormSlot> slots, String classKey, int remainingInClass) {
        DormSlot bestSameClass = null;
        int bestSameClassCount = 0;

        DormSlot bestEmptyFit = null;
        DormSlot bestMostFree = null;

        for (DormSlot slot : slots) {
            if (slot.freeBeds.isEmpty()) {
                continue;
            }
            int sameCount = slot.sameClassCount(classKey);
            if (sameCount > 0) {
                if (bestSameClass == null
                        || sameCount > bestSameClassCount
                        || (sameCount == bestSameClassCount
                        && slot.freeBeds.size() < bestSameClass.freeBeds.size())) {
                    bestSameClass = slot;
                    bestSameClassCount = sameCount;
                }
            }
            if (!classKey.isEmpty() && slot.isEmpty()) {
                if (bestEmptyFit == null) {
                    bestEmptyFit = slot;
                } else {
                    boolean curFits = slot.freeBeds.size() >= remainingInClass;
                    boolean bestFits = bestEmptyFit.freeBeds.size() >= remainingInClass;
                    if (curFits != bestFits) {
                        if (curFits) {
                            bestEmptyFit = slot;
                        }
                    } else if (curFits && slot.freeBeds.size() < bestEmptyFit.freeBeds.size()) {
                        bestEmptyFit = slot;
                    } else if (!curFits && slot.freeBeds.size() > bestEmptyFit.freeBeds.size()) {
                        bestEmptyFit = slot;
                    }
                }
            }
            if (bestMostFree == null || slot.freeBeds.size() > bestMostFree.freeBeds.size()) {
                bestMostFree = slot;
            }
        }

        if (bestSameClass != null) {
            return bestSameClass;
        }
        if (bestEmptyFit != null) {
            return bestEmptyFit;
        }
        return bestMostFree;
    }

    private static String normalizeClass(String className) {
        return className == null ? "" : className.replaceAll("\\s+", "");
    }
}
