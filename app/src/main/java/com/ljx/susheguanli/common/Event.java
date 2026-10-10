package com.ljx.susheguanli.common;

/**
 * 只消费一次的 LiveData 事件（Toast、页面跳转等），避免屏幕旋转后重复触发。
 */
public class Event<T> {
    private final T content;
    private boolean handled;

    public Event(T content) {
        this.content = content;
    }

    /** 第一次调用返回内容，之后返回 null */
    public T getContentIfNotHandled() {
        if (handled) {
            return null;
        }
        handled = true;
        return content;
    }
}
