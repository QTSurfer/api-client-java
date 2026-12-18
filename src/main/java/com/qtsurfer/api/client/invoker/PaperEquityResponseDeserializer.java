package com.qtsurfer.api.client.invoker;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.qtsurfer.api.client.model.GetLiveRunPaperEquity200Response;
import com.qtsurfer.api.client.model.LivePaperEquityCurve;
import com.qtsurfer.api.client.model.LivePaperEquityCurves;

import java.io.IOException;

/** Selects the paper equity response using the collection variant's required member. */
public final class PaperEquityResponseDeserializer extends JsonDeserializer<GetLiveRunPaperEquity200Response> {
    static void configure(ObjectMapper mapper) {
        mapper.addMixIn(GetLiveRunPaperEquity200Response.class, PaperEquityResponseMixin.class);
    }

    /** Decode either the single-curve object or the multi-instrument envelope. */
    @Override
    public GetLiveRunPaperEquity200Response deserialize(JsonParser parser, DeserializationContext context)
            throws IOException {
        JsonNode node = parser.readValueAsTree();
        if (!node.isObject()) {
            return context.reportInputMismatch(GetLiveRunPaperEquity200Response.class,
                    "Expected a paper-equity response object");
        }
        GetLiveRunPaperEquity200Response response = new GetLiveRunPaperEquity200Response();
        if (node.has("curves")) {
            response.setActualInstance(parser.getCodec().treeToValue(node, LivePaperEquityCurves.class));
        } else {
            response.setActualInstance(parser.getCodec().treeToValue(node, LivePaperEquityCurve.class));
        }
        return response;
    }

    @JsonDeserialize(using = PaperEquityResponseDeserializer.class)
    private abstract static class PaperEquityResponseMixin {}
}
