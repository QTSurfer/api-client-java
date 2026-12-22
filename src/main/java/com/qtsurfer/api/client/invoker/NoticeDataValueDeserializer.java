package com.qtsurfer.api.client.invoker;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.qtsurfer.api.client.model.NoticeDataValue;

import java.io.IOException;

/** Selects the notice union variant by its JSON scalar kind. */
public final class NoticeDataValueDeserializer extends JsonDeserializer<NoticeDataValue> {
    static void configure(ObjectMapper mapper) {
        mapper.addMixIn(NoticeDataValue.class, NoticeDataValueMixin.class);
    }

    /** Decode a notice value while preserving its wire type. */
    @Override
    public NoticeDataValue deserialize(JsonParser parser, DeserializationContext context)
            throws IOException {
        return switch (parser.currentToken()) {
            case VALUE_STRING -> new NoticeDataValue(parser.getText());
            case VALUE_NUMBER_INT, VALUE_NUMBER_FLOAT -> new NoticeDataValue(parser.getDecimalValue());
            case VALUE_TRUE, VALUE_FALSE -> new NoticeDataValue(parser.getBooleanValue());
            default -> context.reportInputMismatch(NoticeDataValue.class,
                    "Expected text, a number, or a boolean for notice data");
        };
    }

    @JsonDeserialize(using = NoticeDataValueDeserializer.class)
    private abstract static class NoticeDataValueMixin {}
}
