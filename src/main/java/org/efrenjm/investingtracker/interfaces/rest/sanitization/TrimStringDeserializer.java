package org.efrenjm.investingtracker.interfaces.rest.sanitization;

import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;

public class TrimStringDeserializer extends ValueDeserializer<String> {

	@Override
	public String deserialize(JsonParser parser, DeserializationContext context) {
		String value = parser.getValueAsString();
		return value != null ? value.trim() : null;
	}
}
