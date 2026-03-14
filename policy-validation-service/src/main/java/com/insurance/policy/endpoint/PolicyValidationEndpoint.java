package com.insurance.policy.endpoint;

import com.insurance.policy.service.PolicyValidationService;
import com.insurance.shared.dto.PolicyValidationResultDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.ws.server.endpoint.annotation.Endpoint;
import org.springframework.ws.server.endpoint.annotation.PayloadRoot;
import org.springframework.ws.server.endpoint.annotation.RequestPayload;
import org.springframework.ws.server.endpoint.annotation.ResponsePayload;
import org.springframework.xml.transform.StringSource;

import javax.xml.transform.Source;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.stream.StreamResult;
import java.io.StringWriter;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Policy Validation SOAP Endpoint.
 * Exposes SOAP operations for policy validation.
 * PROJECT_SPEC.md section 4.3 & 6 (SOAP requirement).
 */
@Endpoint
@RequiredArgsConstructor
public class PolicyValidationEndpoint {

    private static final String NAMESPACE_URI = "http://insurance.com/policy/validation";
    private final PolicyValidationService policyValidationService;

    /**
     * SOAP Operation: ValidatePolicy
     */
    @PayloadRoot(namespace = NAMESPACE_URI, localPart = "ValidatePolicyRequest")
    @ResponsePayload
    public Source validatePolicy(@RequestPayload Source request) throws Exception {
        String requestXml = sourceToString(request);
        String policyNumber = extractTagValue(requestXml, "policyNumber");
        String claimType = extractTagValue(requestXml, "claimType");

        PolicyValidationResultDTO result = policyValidationService.validatePolicy(policyNumber, claimType);

        String responseXml = """
                <ns2:ValidatePolicyResponse xmlns:ns2=\"http://insurance.com/policy/validation\">
                    <ns2:policyNumber>%s</ns2:policyNumber>
                    <ns2:valid>%s</ns2:valid>
                    <ns2:covered>%s</ns2:covered>
                    <ns2:message>%s</ns2:message>
                </ns2:ValidatePolicyResponse>
                """.formatted(
                nullSafe(result.getPolicyNumber()),
                result.isValid(),
                result.isCovered(),
                nullSafe(result.getMessage())
        );

        return new StringSource(responseXml);
    }

    private String sourceToString(Source source) throws Exception {
        StringWriter writer = new StringWriter();
        TransformerFactory.newInstance().newTransformer().transform(source, new StreamResult(writer));
        return writer.toString();
    }

    private String extractTagValue(String xml, String tag) {
        Pattern pattern = Pattern.compile("<(?:\\w+:)?" + tag + ">([^<]*)</(?:\\w+:)?" + tag + ">", Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(xml);
        return matcher.find() ? matcher.group(1).trim() : "";
    }

    private String nullSafe(String value) {
        return value == null ? "" : value;
    }
}
