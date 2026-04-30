package org.jeecg.modules.loadcalc.service;

import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class ExchangeRateService {

    // Hardcoded base rates against EUR for simplicity
    // In production, integrate with a real forex API (e.g., OpenExchangeRates, Fixer.io)
    private static final Map<String, Double> RATES = new HashMap<>();

    static {
        RATES.put("EUR", 1.0);
        RATES.put("USD", 1.08);
        RATES.put("GBP", 0.87);
        RATES.put("CNY", 7.85);
        RATES.put("JPY", 162.5);
        RATES.put("AUD", 1.65);
        RATES.put("CAD", 1.47);
        RATES.put("CHF", 0.94);
        RATES.put("SEK", 11.45);
        RATES.put("NOK", 11.72);
        RATES.put("DKK", 7.46);
        RATES.put("PLN", 4.32);
        RATES.put("CZK", 25.1);
        RATES.put("HUF", 394.5);
        RATES.put("RON", 4.97);
        RATES.put("TRY", 34.2);
        RATES.put("BRL", 5.45);
        RATES.put("MXN", 18.2);
        RATES.put("ZAR", 20.1);
        RATES.put("SGD", 1.46);
        RATES.put("HKD", 8.45);
        RATES.put("KRW", 1460.0);
        RATES.put("INR", 90.2);
        RATES.put("AED", 3.97);
        RATES.put("SAR", 4.05);
        RATES.put("RUB", 92.5);
    }

    public Map<String, Double> getRates(String base, java.util.List<String> targets) {
        Double baseRate = RATES.getOrDefault(base, 1.0);
        Map<String, Double> result = new HashMap<>();
        for (String target : targets) {
            Double targetRate = RATES.getOrDefault(target, null);
            if (targetRate != null) {
                // Convert via EUR: target/base = (targetRate/EUR) / (baseRate/EUR)
                result.put(target, targetRate / baseRate);
            }
        }
        return result;
    }

    public Map<String, Double> getAllRates(String base) {
        Double baseRate = RATES.getOrDefault(base, 1.0);
        Map<String, Double> result = new HashMap<>();
        for (Map.Entry<String, Double> entry : RATES.entrySet()) {
            result.put(entry.getKey(), entry.getValue() / baseRate);
        }
        return result;
    }
}
