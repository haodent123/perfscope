package org.jeecg.modules.loadcalc.controller;

import org.jeecg.modules.loadcalc.dto.ApiResponse;
import org.jeecg.modules.loadcalc.service.ExchangeRateService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/loadcalc/exchange-rates")
@RequiredArgsConstructor
public class ExchangeRateController {

    private final ExchangeRateService exchangeRateService;

    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, Double>>> getRates(
            @RequestParam(defaultValue = "EUR") String base,
            @RequestParam(required = false) String target) {

        Map<String, Double> rates;
        if (target != null && !target.isBlank()) {
            List<String> targets = Arrays.asList(target.split(","));
            rates = exchangeRateService.getRates(base, targets);
        } else {
            rates = exchangeRateService.getAllRates(base);
        }
        return ResponseEntity.ok(ApiResponse.ok(rates));
    }
}
