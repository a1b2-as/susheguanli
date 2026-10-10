package com.ljx.susheguanli.stats;

import com.ljx.susheguanli.data.entity.BedStats;
import com.ljx.susheguanli.data.entity.Gender;
import com.ljx.susheguanli.data.entity.GenderCount;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 统计页要展示的全部数字，由几个查询结果拼出来。纯 Java，方便写单元测试。
 */
public class StatsSummary {
    /** 全部宿舍合计 */
    public final BedStats total;
    public final List<BedStats> byBuilding;
    /** 男寝，没有男寝时为 null */
    public final BedStats male;
    /** 女寝，没有女寝时为 null */
    public final BedStats female;
    public final int students;
    public final int unassignedMale;
    public final int unassignedFemale;

    public StatsSummary(List<BedStats> byBuilding, List<BedStats> byGender,
                        List<GenderCount> unassigned, int students) {
        this.byBuilding = byBuilding == null ? Collections.emptyList() : new ArrayList<>(byBuilding);
        this.total = sum(this.byBuilding);
        this.male = find(byGender, Gender.MALE);
        this.female = find(byGender, Gender.FEMALE);
        this.students = students;
        this.unassignedMale = count(unassigned, Gender.MALE);
        this.unassignedFemale = count(unassigned, Gender.FEMALE);
    }

    public int unassigned() {
        return unassignedMale + unassignedFemale;
    }

    public boolean hasDorms() {
        return total.dormCount > 0;
    }

    /** 未分配的男生比男寝空床多出来的人数；床位够时为 0 */
    public int maleShortage() {
        return shortage(unassignedMale, male);
    }

    /** 未分配的女生比女寝空床多出来的人数；床位够时为 0 */
    public int femaleShortage() {
        return shortage(unassignedFemale, female);
    }

    private static int shortage(int waiting, BedStats dorms) {
        int vacant = dorms == null ? 0 : dorms.vacant();
        return Math.max(0, waiting - vacant);
    }

    static BedStats sum(List<BedStats> parts) {
        BedStats t = new BedStats();
        for (BedStats p : parts) {
            t.dormCount += p.dormCount;
            t.beds += p.beds;
            t.occupied += p.occupied;
        }
        return t;
    }

    private static BedStats find(List<BedStats> list, String key) {
        if (list != null) {
            for (BedStats s : list) {
                if (key.equals(s.key)) {
                    return s;
                }
            }
        }
        return null;
    }

    private static int count(List<GenderCount> list, String gender) {
        if (list != null) {
            for (GenderCount c : list) {
                if (gender.equals(c.gender)) {
                    return c.count;
                }
            }
        }
        return 0;
    }
}
