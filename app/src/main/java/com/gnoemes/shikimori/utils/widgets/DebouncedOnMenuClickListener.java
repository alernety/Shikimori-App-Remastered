package com.gnoemes.shikimori.utils.widgets;

import android.os.SystemClock;
import android.view.MenuItem;

import androidx.appcompat.widget.Toolbar;

import java.util.Map;
import java.util.WeakHashMap;

public abstract class DebouncedOnMenuClickListener implements Toolbar.OnMenuItemClickListener {

    private final long minimumInterval;
    private Map<MenuItem, Long> lastClickMap;

    public abstract Boolean onDebouncedClick(MenuItem v);

    public DebouncedOnMenuClickListener(long minimumIntervalMsec) {
        this.minimumInterval = minimumIntervalMsec;
        this.lastClickMap = new WeakHashMap<MenuItem, Long>();
    }

    @Override
    public boolean onMenuItemClick(MenuItem item) {
        Long previousClickTimestamp = lastClickMap.get(item);
        long currentTimestamp = SystemClock.uptimeMillis();

        lastClickMap.put(item, currentTimestamp);
        if(previousClickTimestamp == null || Math.abs(currentTimestamp - previousClickTimestamp) > minimumInterval) {
            return   onDebouncedClick(item);
        }
        return false;
    }
}