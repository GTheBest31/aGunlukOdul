package dev.gthebest.aGunlukOdul.model;

public record PlayerRewardData(long lastClaimEpochSecond, int streak) {

    public static PlayerRewardData empty() {
        return new PlayerRewardData(0L, 0);
    }
}
