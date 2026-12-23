package roppa;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public enum StatusPesanan {
    BARU,
    DIPROSES,
    DISERAHKAN,
    DIBATALKAN,
    SELESAI;

    public boolean isTerminal() {
        return this == DISERAHKAN || this == DIBATALKAN;
    }

    public Set<StatusPesanan> transisiValid() {
        return switch (this) {
            case BARU -> EnumSet.of(DIPROSES, DIBATALKAN);
            case DIPROSES -> EnumSet.of(SELESAI, DISERAHKAN, DIBATALKAN);
            case SELESAI -> EnumSet.of(DISERAHKAN);
            case DISERAHKAN, DIBATALKAN -> EnumSet.noneOf(StatusPesanan.class);
        };
    }

    public List<String> opsiTransisiNama() {
        return transisiValid().stream().map(Enum::name).toList();
    }

    public boolean bolehBertransisiKe(StatusPesanan target) {
        if (target == null || target == this) {
            return false;
        }
        return transisiValid().contains(target);
    }

    public static StatusPesanan dariNamaAman(String raw, StatusPesanan fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            return StatusPesanan.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }
}