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
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.Assert.assertThrows;

import org.bahmni.module.fhir2addlextension.api.BaseFhir2AddlContextSensitiveTest;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.Condition;
import org.hl7.fhir.r4.model.Extension;
import org.hl7.fhir.r4.model.IntegerType;
import org.hl7.fhir.r4.model.Reference;
import org.junit.Test;
import org.openmrs.ConditionVerificationStatus;
import org.openmrs.Diagnosis;
import org.openmrs.api.ValidationException;
import org.openmrs.api.context.Context;
import org.openmrs.module.fhir2.FhirConstants;
import org.openmrs.module.fhir2.api.FhirDiagnosisService;
import org.openmrs.validator.ValidateUtil;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * BAH-5322: end-to-end verification at the FHIR2 service layer - the same code path a real
 * {@code POST} to the Condition/EncounterBundle endpoint goes through - that an encounter-diagnosis
 * Condition with no rank extension can be created without the original 400 ("rank: Cannot be empty
 * or null").
 * <p>
 * {@code BaseFhirService.create()} does {@code translator.toOpenmrsType(resource)}, then
 * {@code validateObject(openmrsObj)} (which calls {@code ValidateUtil.validate(Object)} directly -
 * NOT {@code DiagnosisService.save(...)}), then persists via the DAO. So
 * {@link #diagnosisWithoutRankExtension_createsSuccessfully_rankPersisted()} below calls the real,
 * Spring-autowired {@link FhirDiagnosisService#create(Condition)} to match that path exactly,
 * instead of calling the translator and {@code DiagnosisService.save(...)} separately (an earlier
 * version of this test did that, which a reviewer correctly flagged as not reproducing the original
 * bug, since that save path never runs {@code validateObject}/{@code ValidateUtil}).
 */
public class BahmniDiagnosisTranslatorEndToEndTest extends BaseFhir2AddlContextSensitiveTest {
	
	// Standard OpenMRS test dataset (org/openmrs/include/standardTestDataset.xml), loaded
	// automatically by BaseModuleContextSensitiveTest.
	private static final String PATIENT_UUID = "da7f524f-27ce-4bb2-86d6-6d1d05312bd5"; // patient_id=2
	
	private static final String ENCOUNTER_UUID = "y403fafb-e5e4-42d0-9d11-4f52e89d123r"; // encounter_id=6, patient_id=2
	
	private static final String CONCEPT_UUID = "0cbe2ed3-cd5f-4f46-9459-26127c9265ab"; // concept_id=3, "COUGH SYRUP"
	
	private static final String VERIFICATION_STATUS_SYSTEM = "http://terminology.hl7.org/CodeSystem/condition-ver-status";
	
	@Autowired
	private FhirDiagnosisService diagnosisService;
	
	/**
	 * Documents the root cause: core's real, registered {@code DiagnosisValidator} (reached via
	 * {@code ValidateUtil.validate}, exactly as {@code BaseFhirService.validateObject} calls it)
	 * rejects a null rank with the exact ticket message.
	 */
	@Test
	public void coreDiagnosisValidator_rejectsNullRank() {
		Diagnosis diagnosis = new Diagnosis();
		diagnosis.setPatient(Context.getPatientService().getPatientByUuid(PATIENT_UUID));
		diagnosis.setEncounter(Context.getEncounterService().getEncounterByUuid(ENCOUNTER_UUID));
		diagnosis.setDiagnosis(
		    new org.openmrs.CodedOrFreeText(Context.getConceptService().getConceptByUuid(CONCEPT_UUID), null, null));
		diagnosis.setCertainty(ConditionVerificationStatus.CONFIRMED);
		diagnosis.setRank(null);

		ValidationException validatorException = assertThrows(ValidationException.class,
		    () -> ValidateUtil.validate(diagnosis));
		assertThat(validatorException.getMessage(), containsString("rank"));
	}
	
	/**
	 * The real fix verification. Calls the real, Spring-autowired
	 * {@link FhirDiagnosisService#create} - the same {@code translate -> validateObject -> persist}
	 * path a real {@code POST .../fhir2/R4/EncounterBundle} goes through - with a Condition that
	 * has no diagnosis-rank extension. Before the fix, {@code validateObject} would reject the null
	 * rank exactly as in {@link #coreDiagnosisValidator_rejectsNullRank()}; after the fix the
	 * create must succeed and the persisted diagnosis must have rank 1.
	 */
	@Test
	public void diagnosisWithoutRankExtension_createsSuccessfully_rankPersisted() {
		Condition created = diagnosisService.create(buildDiagnosisCondition());
		
		assertThat(created, notNullValue());
		assertThat(rankExtensionValue(created), equalTo(1));
		
		Condition persisted = diagnosisService.get(created.getIdElement().getIdPart());
		assertThat("rank must actually be persisted, not just set on the in-memory response", rankExtensionValue(persisted),
		    equalTo(1));
		assertThat(persisted.getSubject().getReference(), containsString(PATIENT_UUID));
		assertThat(persisted.getEncounter().getReference(), containsString(ENCOUNTER_UUID));
		assertThat(persisted.getVerificationStatus().getCodingFirstRep().getCode(), equalTo("confirmed"));
	}
	
	private Integer rankExtensionValue(Condition condition) {
		Extension rankExtension = condition.getExtensionByUrl(FhirConstants.DIAGNOSIS_RANK_EXTENSION_URI);
		assertThat("expected a diagnosis-rank extension on the Condition", rankExtension, notNullValue());
		return ((IntegerType) rankExtension.getValue()).getValue();
	}
	
	private Condition buildDiagnosisCondition() {
		Condition condition = new Condition();
		condition.setSubject(new Reference("Patient/" + PATIENT_UUID));
		condition.setEncounter(new Reference("Encounter/" + ENCOUNTER_UUID));
		// No system: ConceptTranslatorImpl resolves a code-only coding directly as a concept uuid.
		condition.setCode(new CodeableConcept().addCoding(new Coding().setCode(CONCEPT_UUID)));
		condition.setVerificationStatus(new CodeableConcept().addCoding(new Coding(VERIFICATION_STATUS_SYSTEM, "confirmed",
		        null)));
		// Deliberately no diagnosis-rank extension - this is what the frontend actually sends today.
		return condition;
	}
}
