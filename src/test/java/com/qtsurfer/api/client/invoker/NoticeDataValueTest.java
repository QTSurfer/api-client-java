package com.qtsurfer.api.client.invoker;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.qtsurfer.api.client.model.NoticeDataValue;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NoticeDataValueTest {
    private final ObjectMapper mapper = ApiClient.createDefaultObjectMapper();

    @Test
    void preservesTheScalarKindInWireRoundTrips() throws Exception {
        for (var value : new NoticeDataValue[] {
                new NoticeDataValue("1.50"), new NoticeDataValue(new BigDecimal("1.50")), new NoticeDataValue(false)
        }) {
            var result = mapper.readValue(mapper.writeValueAsBytes(value), NoticeDataValue.class);
            assertEquals(value.getActualInstance(), result.getActualInstance());
        }
    }
}
