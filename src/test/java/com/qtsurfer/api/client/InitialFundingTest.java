package com.qtsurfer.api.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.qtsurfer.api.client.invoker.ApiClient;
import com.qtsurfer.api.client.model.InitialFunding;
import com.qtsurfer.api.client.model.LivePaperConfig;
import com.qtsurfer.api.client.model.SweepBaseConfig;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InitialFundingTest {
    private final ObjectMapper mapper = ApiClient.createDefaultObjectMapper();

    @Test
    void sweepFundingSerializesScalarAndCurrencyMapWithoutWrapping() throws Exception {
        var scalar = new SweepBaseConfig().initialFunding(InitialFunding.of(100));
        assertTrue(mapper.valueToTree(scalar).get("initialFunding").isNumber());

        var byCurrency = new SweepBaseConfig().initialFunding(InitialFunding.byCurrency(Map.of("SOL", 10, "WETH", 0.5)));
        var json = mapper.valueToTree(byCurrency);
        assertEquals(10, json.get("initialFunding").get("SOL").intValue());
        assertEquals(0.5, json.get("initialFunding").get("WETH").doubleValue());
    }

    @Test
    void paperFundingPreservesEitherShapeWhenReturned() throws Exception {
        var scalar = mapper.readValue("{\"initialFunding\":100}", LivePaperConfig.class);
        assertEquals(InitialFunding.of(100), scalar.getInitialFunding());

        var byCurrency = mapper.readValue("{\"initialFunding\":{\"USDT\":0.5}}", LivePaperConfig.class);
        assertEquals(InitialFunding.byCurrency(Map.of("USDT", 0.5)), byCurrency.getInitialFunding());
        assertThrows(IllegalArgumentException.class, () -> InitialFunding.fromJson(mapper.readTree("{\"USDT\":true}")));
    }
}
