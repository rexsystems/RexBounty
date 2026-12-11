package me.rexsystems.rexBounty.config;

import me.rexsystems.rexBounty.util.Money;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * One immutable read of config.yml. A reload swaps in a new instance.
 */
public record Settings(
        boolean enabled,
        boolean compactNumbers,
        String currencyFormat,
        String anonymousName,
        int topSize,
        BigDecimal minAmount,
        BigDecimal maxAmount,
        BigDecimal maxTotal,
        BigDecimal placeTaxPercent,
        int placeCooldownSeconds,
        boolean allowOfflineTargets,
        boolean allowAnonymous,
        BigDecimal claimTaxPercent,
        List<String> disabledWorlds,
        boolean sameIpCheck,
        boolean blockContributorClaims,
        long expireHours,
        boolean refundOnExpire,
        boolean refundOnRemove,
        boolean broadcastPlace,
        BigDecimal broadcastPlaceMin,
        boolean broadcastClaim,
        boolean broadcastExpire,
        boolean notifyTarget,
        MenuSpec menu,
        Map<String, SoundSpec> sounds,
        Map<String, String> messages,
        List<String> help,
        List<String> adminHelp
) {

    public String money(BigDecimal amount) {
        String number = Money.format(amount, compactNumbers);
        String format = currencyFormat == null || currencyFormat.isBlank() ? "{amount}" : currencyFormat;
        return format.replace("{amount}", number);
    }

    public boolean worldDisabled(String world) {
        if (world == null) {
            return false;
        }
        for (String name : disabledWorlds) {
            if (name != null && name.equalsIgnoreCase(world)) {
                return true;
            }
        }
        return false;
    }

    public SoundSpec sound(String key) {
        return sounds.get(key.toLowerCase(Locale.ROOT));
    }

    public String message(String path) {
        return messages.getOrDefault(path, "");
    }

    public String prefix() {
        return message("prefix");
    }

    public String prefixed(String path) {
        return message(path).replace("<prefix>", prefix()).replace("{prefix}", prefix());
    }
}
