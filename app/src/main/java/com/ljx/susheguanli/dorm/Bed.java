package com.ljx.susheguanli.dorm;

import com.ljx.susheguanli.data.entity.Student;

import java.util.ArrayList;
import java.util.List;

/**
 * 宿舍里的一个床位，以及住在上面的学生（空床为 null）。
 */
public class Bed {
    public final int number;
    public final Student student;

    public Bed(int number, Student student) {
        this.number = number;
        this.student = student;
    }

    public boolean isEmpty() {
        return student == null;
    }

    /** 按床位号 1..capacity 排好，把学生放到各自的床位上 */
    public static List<Bed> layout(int capacity, List<Student> students) {
        Student[] byBed = new Student[capacity + 1];
        if (students != null) {
            for (Student s : students) {
                if (s.bedNo != null && s.bedNo >= 1 && s.bedNo <= capacity) {
                    byBed[s.bedNo] = s;
                }
            }
        }
        List<Bed> beds = new ArrayList<>(capacity);
        for (int i = 1; i <= capacity; i++) {
            beds.add(new Bed(i, byBed[i]));
        }
        return beds;
    }
}
