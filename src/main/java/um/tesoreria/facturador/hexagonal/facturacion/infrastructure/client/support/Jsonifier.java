package um.tesoreria.facturador.hexagonal.facturacion.infrastructure.client.support;

import tools.jackson.databind.DeserializationFeature;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.ObjectWriter;
import tools.jackson.databind.json.JsonMapper;

public final class Jsonifier {

    private Jsonifier() {
    }

    public static <T> Builder<T> builder(T object) {
        return new Builder<>(object);
    }

    public static class Builder<T> {
        private final T object;
        private boolean prettyPrint = true;

        private Builder(T object) {
            this.object = object;
        }

        public Builder<T> pretty(boolean pretty) {
            this.prettyPrint = pretty;
            return this;
        }

        public String build() {
            return jsonify();
        }

        private String jsonify() {
            try {
                ObjectMapper mapper = JsonMapper.builder().disable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)
                        .findAndAddModules()
                        .build();

                ObjectWriter writer = prettyPrint
                        ? mapper.writerWithDefaultPrettyPrinter()
                        : mapper.writer();

                return writer.writeValueAsString(object);
            } catch (JacksonException e) {
                return "jsonify error: " + e.getMessage();
            }
        }
    }
}
