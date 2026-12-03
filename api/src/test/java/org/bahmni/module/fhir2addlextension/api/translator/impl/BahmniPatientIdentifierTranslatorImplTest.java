package org.bahmni.module.fhir2addlextension.api.translator.impl;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;

import org.bahmni.module.fhir2addlextension.api.BahmniFhirConstants;
import org.hl7.fhir.r4.model.Extension;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.StringType;
import org.junit.Before;
import org.junit.Test;
import org.openmrs.PatientIdentifier;
import org.openmrs.PatientProgram;

public class BahmniPatientIdentifierTranslatorImplTest {
	
	private BahmniPatientIdentifierTranslatorImpl translator;
	
	@Before
	public void setup() {
		translator = new BahmniPatientIdentifierTranslatorImpl();
	}
	
	private PatientIdentifier identifier(PatientProgram patientProgram) {
		PatientIdentifier identifier = new PatientIdentifier();
		identifier.setIdentifier("AB0001");
		identifier.setPatientProgram(patientProgram);
		return identifier;
	}
	
	@Test
	public void toFhirResource_shouldAddProgramReferenceExtensionWithProgramUuid() {
		PatientProgram patientProgram = new PatientProgram();
		patientProgram.setUuid("program-uuid");
		
		Identifier result = translator.toFhirResource(identifier(patientProgram));
		
		assertThat(result.getValue(), equalTo("AB0001"));
		Extension extension = result.getExtensionByUrl(BahmniFhirConstants.FHIR_EXT_PATIENT_IDENTIFIER_PROGRAM_REFERENCE);
		assertThat(extension, notNullValue());
		assertThat(((StringType) extension.getValue()).getValue(), equalTo("program-uuid"));
	}
	
	@Test
	public void toFhirResource_shouldNotAddExtensionWhenIdentifierHasNoPatientProgram() {
		Identifier result = translator.toFhirResource(identifier(null));
		
		assertThat(result.hasExtension(BahmniFhirConstants.FHIR_EXT_PATIENT_IDENTIFIER_PROGRAM_REFERENCE), equalTo(false));
	}
	
	@Test
	public void toFhirResource_shouldReturnNullForVoidedIdentifier() {
		PatientIdentifier identifier = identifier(new PatientProgram());
		identifier.setVoided(true);
		
		assertThat(translator.toFhirResource(identifier), nullValue());
	}
}
