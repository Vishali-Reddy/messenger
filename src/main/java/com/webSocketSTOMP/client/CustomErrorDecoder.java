package com.webSocketSTOMP.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.webSocketSTOMP.exception.ErrorResponse;
import com.webSocketSTOMP.exception.FeignClientException;
import feign.Response;
import feign.Util;
import feign.codec.ErrorDecoder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

public class CustomErrorDecoder implements ErrorDecoder {

    private static final Logger logger = LoggerFactory.getLogger(CustomErrorDecoder.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public Exception decode(String methodKey, Response response) {
        try {
            logger.error("Feign call failed. Method: {}, URL: {}, Status: {}",
                    methodKey, response.request().url(), response.status());

            String body = response.body() != null
                    ? Util.toString(response.body().asReader(StandardCharsets.UTF_8))
                    : "";

            logger.error("Feign Error Response Body: {}", body);

            if (!body.isEmpty()) {
                try {
                    ErrorResponse errorResponse = objectMapper.readValue(body, ErrorResponse.class);

                    if (errorResponse.getError() != null) {
                        return new FeignClientException(
                                errorResponse.getError().getErrorCode(),
                                errorResponse.getError().getErrorMessage(),
                                errorResponse.getMessage()
                        );
                    } else {
                        return new FeignClientException(
                                response.status(),
                                errorResponse.getMessage(),
                                "Unknown error"
                        );
                    }
                } catch (Exception parseEx) {
                    logger.error("Failed to parse error body as ErrorResponse", parseEx);
                    return new FeignClientException(response.status(),
                            "Unable to parse error response",
                            body);
                }
            }

            return new FeignClientException(response.status(),
                    "Empty error response body",
                    "No details");

        } catch (IOException e) {
            logger.error("IOException while decoding Feign error", e);
            return new FeignClientException(response.status(),
                    "IOException occurred",
                    e.getMessage());
        }
    }
}