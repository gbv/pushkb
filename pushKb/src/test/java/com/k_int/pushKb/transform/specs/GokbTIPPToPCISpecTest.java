package com.k_int.pushKb.transform.specs;


import com.k_int.proteus.ComponentSpec;
import com.k_int.pushKb.Application;
import com.k_int.pushKb.proteus.ProteusService;
import com.k_int.pushKb.services.FileLoaderService;
import io.micronaut.context.env.Environment;
import io.micronaut.core.type.Argument;
import io.micronaut.json.tree.JsonNode;
import io.micronaut.serde.ObjectMapper;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

@Slf4j
@MicronautTest(application = Application.class, environments = Environment.TEST, startApplication = false,transactional = false, rollback = true)
public class GokbTIPPToPCISpecTest {

	@Inject
	ObjectMapper objectMapper;

	@Inject
	FileLoaderService fileLoaderService;


	@Test
	void shouldConvertTIPPToPCI() throws IOException {
		final ProteusService proteusService = new ProteusService(objectMapper, fileLoaderService);
		final String TIPP_TRANSFORM_FILE = "GOKBScroll_TIPP_ERM_transformV1.json";
		JsonNode tippSpec = fileLoaderService.readJsonFile(TIPP_TRANSFORM_FILE, FileLoaderService.TRANSFORM_SPEC_PATH);
		ComponentSpec<JsonNode> spec = proteusService.loadSpec(tippSpec);

		List<JsonNode> tippList;
		try (InputStream in = Thread.currentThread().getContextClassLoader().getResourceAsStream("preTransformTIPPs.json")) {
			if (in == null) {
				throw new RuntimeException("Cannot find resource file 'preTransformTIPPS.json'");
			}
			tippList = objectMapper.readValue(in, Argument.listOf(JsonNode.class));
		} catch (Exception e) {
			throw new RuntimeException("Failed to load or parse JSON", e);
		}

		// Should this be included in the preTransformJson?
		HashMap<String, JsonNode> preTransformJsonMap = new HashMap<>(Map.ofEntries(
			new AbstractMap.SimpleEntry<>("sessionId", JsonNode.createStringNode("testSessionId")),
			new AbstractMap.SimpleEntry<>("chunkId", JsonNode.createStringNode("testchunkId")),
			new AbstractMap.SimpleEntry<>("pushableId", JsonNode.createStringNode("testPushableId")),
			new AbstractMap.SimpleEntry<>("pushKbUrl", JsonNode.createStringNode("http://www.testurl.co.uk")),
			new AbstractMap.SimpleEntry<>("records", JsonNode.createArrayNode(tippList))
		));

		JsonNode expectedOutput;
		try (InputStream in = getClass().getResourceAsStream("/postTransformTIPPs.json")) {
			expectedOutput = objectMapper.readValue(in, JsonNode.class);
		}

		JsonNode actualOutput = proteusService.convert(spec, JsonNode.createObjectNode(preTransformJsonMap));

		Set<JsonNode> actualSet = StreamSupport.stream(actualOutput.get("records").values().spliterator(), false)
			.collect(Collectors.toSet());

		Set<JsonNode> expectedSet = StreamSupport.stream(expectedOutput.values().spliterator(), false)
			.collect(Collectors.toSet());

		Assertions.assertEquals(expectedSet, actualSet);

	}

}
