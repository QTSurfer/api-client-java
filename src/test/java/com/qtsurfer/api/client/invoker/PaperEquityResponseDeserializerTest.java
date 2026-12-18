package com.qtsurfer.api.client.invoker;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.qtsurfer.api.client.model.GetLiveRunPaperEquity200Response;
import com.qtsurfer.api.client.model.LivePaperEquityCurve;
import com.qtsurfer.api.client.model.LivePaperEquityCurves;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class PaperEquityResponseDeserializerTest {
    private final ObjectMapper mapper = ApiClient.createDefaultObjectMapper();

    @Test
    void selectsSingleCurveWithoutTheCollectionMember() throws Exception {
        GetLiveRunPaperEquity200Response response = mapper.readValue(
                "{\"gaps\":[],\"measure\":\"totalPnl\",\"futureField\":true}",
                GetLiveRunPaperEquity200Response.class);
        assertInstanceOf(LivePaperEquityCurve.class, response.getActualInstance());
        assertEquals("totalPnl", response.getLivePaperEquityCurve().getMeasure().getValue());
    }

    @Test
    void selectsMultiInstrumentEnvelopeWithCurves() throws Exception {
        GetLiveRunPaperEquity200Response response = mapper.readValue(
                "{\"curves\":[{\"gaps\":[],\"measure\":\"totalPnl\"}]}",
                GetLiveRunPaperEquity200Response.class);
        assertInstanceOf(LivePaperEquityCurves.class, response.getActualInstance());
        assertEquals(1, response.getLivePaperEquityCurves().getCurves().size());
    }
}
