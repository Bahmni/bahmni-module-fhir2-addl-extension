/*
 * This Source Code Form is subject to the terms of the Mozilla Public License,
 * v. 2.0. If a copy of the MPL was not distributed with this file, You can
 * obtain one at http://mozilla.org/MPL/2.0/. OpenMRS is also distributed under
 * the terms of the Healthcare Disclaimer located at http://openmrs.org/license.
 *
 * Copyright (C) OpenMRS Inc. OpenMRS is a registered trademark and the OpenMRS
 * graphic logo is a trademark of OpenMRS Inc.
 */
package org.bahmni.module.fhir2addlextension.api.translator.impl;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.sameInstance;
import static org.mockito.Mockito.when;

import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.Condition;
import org.hl7.fhir.r4.model.Extension;
import org.hl7.fhir.r4.model.IntegerType;
import org.hl7.fhir.r4.model.Reference;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.openmrs.Concept;
import org.openmrs.ConditionVerificationStatus;
import org.openmrs.Diagnosis;
import org.openmrs.Encounter;
import org.openmrs.Patient;
import org.openmrs.User;
import org.openmrs.module.fhir2.FhirConstants;
import org.openmrs.module.fhir2.api.translators.ConceptTranslator;
import org.openmrs.module.fhir2.api.translators.EncounterReferenceTranslator;
import org.openmrs.module.fhir2.api.translators.PatientReferenceTranslator;
import org.openmrs.module.fhir2.api.translators.PractitionerReferenceTranslator;

/**
 * Unit tests for BahmniDiagnosisTranslatorImpl (BAH-5322). OpenMRS core rejects a Diagnosis with a
 * null rank, but FHIR2 only sets the rank when the diagnosis-rank extension is present. These tests
 * verify that a missing rank is defaulted to primary (1), that an explicit rank is preserved, and
 * that the rest of the FHIR2 translation is left untouched. {@literal @InjectMocks} runs the real
 * translator with the parent-class collaborators mocked.
 */
@RunWith(MockitoJUnitRunner.class)
public class BahmniDiagnosisTranslatorImplTest {
	
	private static final String PATIENT_REF = "Patient/patient-uuid";
	
	private static final String ENCOUNTER_REF = "Encounter/encounter-uuid";
	
	private static final String VERIFICATION_STATUS_SYSTEM = "http://terminology.hl7.org/CodeSystem/condition-ver-status";
	
	// Parent class (DiagnosisTranslatorImpl) dependencies injected via @InjectMocks
	@Mock
	private PatientReferenceTranslator patientReferenceTranslator;
	
	@Mock
	private EncounterReferenceTranslator<Encounter> encounterReferenceTranslator;
	
	@Mock
	private PractitionerReferenceTranslator<User> practitionerReferenceTranslator;
	
	@Mock
	private ConceptTranslator conceptTranslator;
	
	@InjectMocks
	private BahmniDiagnosisTranslatorImpl translator;
	
	// ========== rank ==========
	
	@Test
	public void toOpenmrsType_defaultsRankToPrimaryWhenRankExtensionIsAbsent() {
		Condition condition = buildCondition("confirmed");
		
		Diagnosis result = translator.toOpenmrsType(new Diagnosis(), condition);
		
		assertThat(result.getRank(), equalTo(1));
	}
	
	@Test
	public void toOpenmrsType_singleArgumentOverloadAlsoDefaultsRank() {
		Condition condition = buildCondition("provisional");
		
		Diagnosis result = translator.toOpenmrsType(condition);
		
		assertThat(result.getRank(), equalTo(1));
	}
	
	@Test
	public void toOpenmrsType_keepsRankWhenRankExtensionIsPresent() {
		Condition condition = buildCondition("confirmed");
		condition.addExtension(new Extension(FhirConstants.DIAGNOSIS_RANK_EXTENSION_URI, new IntegerType(2)));
		
		Diagnosis result = translator.toOpenmrsType(new Diagnosis(), condition);
		
		assertThat(result.getRank(), equalTo(2));
	}
	
	@Test
	public void toOpenmrsType_keepsRankAlreadySetOnExistingDiagnosis() {
		Diagnosis existing = new Diagnosis();
		existing.setRank(2);
		
		Diagnosis result = translator.toOpenmrsType(existing, buildCondition("confirmed"));
		
		assertThat(result.getRank(), equalTo(2));
	}
	
	// ========== other fields unaffected ==========
	
	@Test
	public void toOpenmrsType_stillTranslatesConfirmedCertaintyPatientAndEncounter() {
		Patient patient = new Patient();
		Encounter encounter = new Encounter();
		Concept concept = new Concept();
		when(patientReferenceTranslator.toOpenmrsType(org.mockito.ArgumentMatchers.any(Reference.class)))
		        .thenReturn(patient);
		when(encounterReferenceTranslator.toOpenmrsType(org.mockito.ArgumentMatchers.any(Reference.class))).thenReturn(
		    encounter);
		when(conceptTranslator.toOpenmrsType(org.mockito.ArgumentMatchers.any(CodeableConcept.class))).thenReturn(concept);
		
		Diagnosis result = translator.toOpenmrsType(new Diagnosis(), buildCondition("confirmed"));
		
		assertThat(result.getCertainty(), equalTo(ConditionVerificationStatus.CONFIRMED));
		assertThat(result.getPatient(), sameInstance(patient));
		assertThat(result.getEncounter(), sameInstance(encounter));
		assertThat(result.getDiagnosis(), notNullValue());
		assertThat(result.getDiagnosis().getCoded(), sameInstance(concept));
		assertThat(result.getRank(), equalTo(1));
	}
	
	@Test
	public void toOpenmrsType_stillTranslatesProvisionalCertainty() {
		Diagnosis result = translator.toOpenmrsType(new Diagnosis(), buildCondition("provisional"));
		
		assertThat(result.getCertainty(), equalTo(ConditionVerificationStatus.PROVISIONAL));
		assertThat(result.getRank(), equalTo(1));
	}
	
	private Condition buildCondition(String verificationStatusCode) {
		Condition condition = new Condition();
		condition.setSubject(new Reference(PATIENT_REF));
		condition.setEncounter(new Reference(ENCOUNTER_REF));
		condition.setCode(new CodeableConcept().addCoding(new Coding("http://example.org", "123", "Test diagnosis")));
		condition.setVerificationStatus(new CodeableConcept().addCoding(new Coding(VERIFICATION_STATUS_SYSTEM,
		        verificationStatusCode, null)));
		return condition;
	}
}
