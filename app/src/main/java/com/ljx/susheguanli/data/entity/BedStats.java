package com.ljx.susheguanli.data.entity;

/**
 * 一组宿舍（一栋楼，或全部男寝 / 女寝）的床位汇总。
 * key 是楼栋名或性别取值，取决于按什么分组。
 */
public class BedStats {
    public String key;
    public int dormCount;
    public int beds;
    public int occupied;

    public int vacant() {
        return Math.max(0, beds - occupied);
    }

    /** 入住率，0～100 的整数，四舍五入；没有床位时为 0 */
    public int occupancyPercent() {
        return beds == 0 ? 0 : Math.round(occupied * 100f / beds);
    }
}
