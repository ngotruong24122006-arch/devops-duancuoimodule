package com.olp.progressservice.service;

/** Tính phần trăm hoàn thành, tách riêng để dễ kiểm thử. */
public final class ProgressCalculator {

    private ProgressCalculator() {
    }

    /** Làm tròn xuống; chỉ đạt 100 khi hoàn thành đủ mọi bài. Tổng bằng 0 thì là 0%. */
    public static int percent(long completed, long total) {
        if (total <= 0 || completed <= 0) {
            return 0;
        }
        long capped = Math.min(completed, total);
        return (int) (capped * 100 / total);
    }
}
