package integrationmapper.engine.model;

import java.util.List;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import integrationmapper.engine.config.SecretResolver;
import integrationmapper.engine.format.XmlFormat;

/**
 * One integration. In {@code config/services/<id>.json} it is the editable draft plus {@code activeVersion}, the
 * version that is live. Inside a version file it is the published copy, with {@code version} set.
 * {@code input} and {@code output} name payload definitions in the library (D-9).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
// Console-only fields: the display name, which contract operation the target came from and the headers added on the
// board (D-27, plain request link targets); the engine runs on target and links.
@JsonIgnoreProperties({"name", "contract", "operationId", "addedHeaders"})
public record ServiceDefinition(String id, String version, String activeVersion, String input, String output,
        Target target, Auth auth, Mapping request, Mapping response, Formats formats) {

    public ServiceDefinition(String id, String version, String activeVersion, String input, String output, Target target,
            Auth auth, Mapping request, Mapping response) {
        this(id, version, activeVersion, input, output, target, auth, request, response, null);
    }

    /**
     * The external operation. {@code path} may contain {@code {name}} placeholders filled from the request script's
     * {@code path} object. {@code connection} names the connection that gives the base URL in each environment
     * (D-26); a literal {@code baseUrl} is only for files written before connections and for tests. {@code soap}:
     * the SOAP details of a SOAP operation (D-30), with method POST and request format {@code soap}.
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Target(String baseUrl, String method, String path, String connection, SoapTarget soap) {

        public Target(String baseUrl, String method, String path) {
            this(baseUrl, method, path, null, null);
        }

        public Target(String baseUrl, String method, String path, String connection) {
            this(baseUrl, method, path, connection, null);
        }
    }

    /**
     * How the external system is authenticated. {@code bearer}: {@code Authorization: Bearer <secret>}.
     * {@code apiKey}: the secret in header or query parameter {@code name}. {@code basic} (D-30):
     * {@code Authorization: Basic} from a secret {@code username:password}. The secret itself is never stored here
     * ({@link SecretResolver}).
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Auth(String type, String in, String name) {

        public void check(String slug) {
            boolean ok = "bearer".equals(type) || "basic".equals(type)
                    || ("apiKey".equals(type) && ("header".equals(in) || "query".equals(in)) && name != null && !name.isBlank());
            if (!ok) {
                throw new IllegalArgumentException("Integration " + slug
                        + ": auth must be {\"type\":\"bearer\"}, {\"type\":\"basic\"} or {\"type\":\"apiKey\",\"in\":\"header|query\",\"name\":\"...\"}");
            }
        }

        /** A Basic auth secret must be {@code username:password}; checked at publish, with the secret in hand. */
        public void checkSecret(String slug, String secret) {
            if ("basic".equals(type) && (secret == null || !secret.contains(":"))) {
                throw new IllegalArgumentException("Integration " + slug + ": for Basic auth the secret must be username:password");
            }
        }
    }

    /**
     * Wire formats (D-24, D-29, D-30). {@code request}: how the body goes to the external system, {@code json},
     * {@code xml}, {@code binary} (one file as the raw body), {@code multipart} or {@code soap} (a SOAP envelope,
     * described by {@code target.soap}); its answer is read by its
     * Content-Type either way. {@code output}: what callers get back, {@code json}, {@code xml} or {@code binary}
     * (one file as raw bytes). Missing means json. An XML document needs one root element: {@code requestRoot} and
     * {@code outputRoot} name it.
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Formats(String request, String requestRoot, String output, String outputRoot) {

        static final Formats JSON = new Formats(null, null, null, null);
        static final List<String> REQUEST_FORMATS = List.of("json", "xml", "binary", "multipart", "soap");
        static final List<String> OUTPUT_FORMATS = List.of("json", "xml", "binary");

        public boolean requestXml() {
            return "xml".equals(request);
        }

        public boolean outputXml() {
            return "xml".equals(output);
        }

        public boolean requestBinary() {
            return "binary".equals(request);
        }

        public boolean requestMultipart() {
            return "multipart".equals(request);
        }

        public boolean requestSoap() {
            return "soap".equals(request);
        }

        public boolean outputBinary() {
            return "binary".equals(output);
        }

        public void check(String slug) {
            if (request != null && !REQUEST_FORMATS.contains(request)) {
                throw new IllegalArgumentException("Integration " + slug + ": request format must be json, xml, binary, multipart or soap, not "
                        + request);
            }
            if (output != null && !OUTPUT_FORMATS.contains(output)) {
                throw new IllegalArgumentException("Integration " + slug + ": output format must be json, xml or binary, not " + output);
            }
            if (requestXml()) {
                XmlFormat.checkRoot(requestRoot, "request root element");
            }
            if (outputXml()) {
                XmlFormat.checkRoot(outputRoot, "output root element");
            }
        }
    }

    /** The formats, with JSON for anything not set. */
    public Formats wire() {
        return formats == null ? Formats.JSON : formats;
    }

    public record Mapping(List<Link> links) {
    }

    /**
     * Request links: {@code from} is an Input field id, {@code to} a dotted path starting with path/query/headers/body.
     * Response links: {@code from} is a dotted path in the external response, {@code to} an Output field id.
     */
    public record Link(String from, String to) {
    }

    public ServiceDefinition withVersion(String v) {
        return new ServiceDefinition(id, v, null, input, output, target, auth, request, response, formats);
    }
}
