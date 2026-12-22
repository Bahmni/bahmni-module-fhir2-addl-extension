package org.bahmni.module.fhir2addlextension.api.translator.impl;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.instanceOf;

import org.bahmni.module.fhir2addlextension.api.BaseFhir2AddlContextSensitiveTest;
import org.junit.Test;
import org.openmrs.module.fhir2.api.translators.DiagnosisTranslator;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Verifies in the real Spring context that BahmniDiagnosisTranslatorImpl is the bean injected for
 * DiagnosisTranslator (it must win over FHIR2's own DiagnosisTranslatorImpl via {@literal @Primary}
 * ).
 */
public class BahmniDiagnosisTranslatorWiringTest extends BaseFhir2AddlContextSensitiveTest {
	
	@Autowired
	private DiagnosisTranslator diagnosisTranslator;
	
	@Test
	public void diagnosisTranslatorBeanIsTheBahmniOverride() {
		assertThat(diagnosisTranslator, instanceOf(BahmniDiagnosisTranslatorImpl.class));
	}
}
