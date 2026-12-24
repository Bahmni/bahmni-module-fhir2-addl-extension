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
import static org.junit.Assert.fail;

import org.bahmni.module.fhir2addlextension.api.BaseFhir2AddlContextSensitiveTest;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.Condition;
import org.hl7.fhir.r4.model.Reference;
import org.junit.Test;
import org.openmrs.ConditionVerificationStatus;
import org.openmrs.Diagnosis;
import org.openmrs.Encounter;
import org.openmrs.Patient;
import org.openmrs.api.ValidationException;
import org.openmrs.api.context.Context;
import org.openmrs.module.fhir2.api.translators.DiagnosisTranslator;
import org.openmrs.validator.ValidateUtil;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * BAH-5322: genuine end-to-end verification that a diagnosis Condition with no rank extension can
 * be saved without hitting OpenMRS core's real {@code org.openmrs.validator.DiagnosisValidator}
 * (the thing that produced the original 400, "rank: Cannot be empty or null").
 * <p>
 * Unlike {@link BahmniDiagnosisTranslatorImplTest} (collaborators mocked) and
 * {@link BahmniDiagnosisTranslatorWiringTest} (only checks which bean is injected), this test runs
 * against the real Spring/Hibernate context: the real {@code DiagnosisTranslator} bean resolves a
 * real {@link Patient}/{@link Encounter}/{@link org.openmrs.Concept} from the standard OpenMRS test
 * dataset, and the resulting {@link Diagnosis} is saved through the real
 * {@code Context.getDiagnosisService().save(...)}. That save path does NOT invoke core's
 * {@code DiagnosisValidator} - {@code RequiredDataAdvice} only validates {@code save*}/
 * {@code create*} methods whose name ends with the saved type's simple name, and plain {@code save}
 * does not qualify - so a null rank is instead rejected by Hibernate's NOT NULL column constraint.
 * The validator itself is only reached directly, via {@code ValidateUtil.validate(Object)}, which
 * is what {@link #coreDiagnosisValidator_rejectsNullRank()} below exercises. See that test's
 * javadoc for the full explanation.
 */
public class BahmniDiagnosisTranslatorEndToEndTest extends BaseFhir2AddlContextSensitiveTest {
	
	// Standard OpenMRS test dataset (org/openmrs/include/standardTestDataset.xml), loaded
	// automatically by BaseModuleContextSensitiveTest.
	private static final String PATIENT_UUID = "da7f524f-27ce-4bb2-86d6-6d1d05312bd5"; // patient_id=2
	
	private static final String ENCOUNTER_UUID = "y403fafb-e5e4-42d0-9d11-4f52e89d123r"; // encounter_id=6, patient_id=2
	
	private static final String CONCEPT_UUID = "0cbe2ed3-cd5f-4f46-9459-26127c9265ab"; // concept_id=3, "COUGH SYRUP"
	
	private static final String VERIFICATION_STATUS_SYSTEM = "http://terminology.hl7.org/CodeSystem/condition-ver-status";
	
	@Autowired
	private DiagnosisTranslator diagnosisTranslator;
	
	/**
	 * Regression/documentation test: proves the root cause concretely by invoking core's real,
	 * registered {@code org.openmrs.validator.DiagnosisValidator} (annotated
	 * {@code @Handler(supports = Diagnosis.class, order = 50)}) the same way OpenMRS's own
	 * save-path AOP advice ({@code RequiredDataAdvice}) does: via
	 * {@code ValidateUtil.validate(Object)}. No mocks are involved here - this resolves the
	 * validator through the real handler registry built from the real application context.
	 * <p>
	 * Reportable finding (not a bug in this module): calling
	 * {@code Context.getDiagnosisService().save(...)} directly with a null rank does *not* surface
	 * this validator's message in this environment, because {@code RequiredDataAdvice} only runs
	 * validation for methods whose name ends with the saved type's simple name (e.g.
	 * {@code savePatient}, {@code saveEncounter}); {@code DiagnosisService.save(Diagnosis)} is
	 * named plainly {@code save}, so that advice skips it, and the null rank is instead caught
	 * later by Hibernate's own NOT NULL column constraint ({@code PropertyValueException}, not a
	 * {@code ValidationException}). That is pre-existing OpenMRS core/platform AOP behaviour,
	 * unrelated to this module's fix; both real rejection paths are asserted below so this is
	 * documented rather than hidden.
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

		// Supplementary: the real DiagnosisService.save(...) call path still rejects a null rank,
		// just via a different exception (see javadoc above).
		assertThrows(org.hibernate.PropertyValueException.class, () -> Context.getDiagnosisService().save(diagnosis));
	}
	
	/**
	 * The real fix verification (primary goal). Builds a FHIR {@code Condition} the way the
	 * bahmni-apps-frontend actually sends one for an encounter diagnosis: real patient/encounter
	 * references, a real coded concept, confirmed verification status, and - critically - NO
	 * diagnosis-rank extension. Translates it with the real, Spring-autowired
	 * {@code DiagnosisTranslator} bean (verified elsewhere to be
	 * {@link BahmniDiagnosisTranslatorImpl}) and saves the result through the real
	 * {@code DiagnosisService.save(...)}. Before the fix this save would have thrown Hibernate's
	 * {@code PropertyValueException} for the same null-rank reason documented in
	 * {@link #coreDiagnosisValidator_rejectsNullRank()} (that test exercises core's
	 * {@code DiagnosisValidator} directly via {@code ValidateUtil}, since the plain
	 * {@code DiagnosisService.save} path never reaches it); after the fix this save must succeed,
	 * and the persisted diagnosis must have rank 1.
	 */
	@Test
	public void diagnosisWithoutRankExtension_translatesAndSavesSuccessfully_rankPersisted() {
		Condition condition = buildDiagnosisCondition();
		
		Diagnosis translated = diagnosisTranslator.toOpenmrsType(new Diagnosis(), condition);
		assertThat("translator must default the missing rank before the save that follows", translated.getRank(), equalTo(1));
		
		Diagnosis saved;
		try {
			saved = Context.getDiagnosisService().save(translated);
		}
		catch (RuntimeException e) {
			fail("Saving a diagnosis translated with the rank already defaulted to 1 must not be rejected "
			        + "(this is the exact 400 reported in BAH-5322, which happened because rank was still null "
			        + "at this point without the fix): " + e.getMessage());
			return;
		}
		
		assertThat(saved, notNullValue());
		assertThat(saved.getRank(), equalTo(1));
		
		Context.flushSession();
		Context.clearSession();
		
		Diagnosis persisted = Context.getDiagnosisService().getDiagnosis(saved.getDiagnosisId());
		assertThat("rank must actually be persisted as 1, not just set on the in-memory object", persisted.getRank(),
		    equalTo(1));
		assertThat(persisted.getPatient().getUuid(), equalTo(PATIENT_UUID));
		assertThat(persisted.getEncounter().getUuid(), equalTo(ENCOUNTER_UUID));
		assertThat(persisted.getCertainty(), equalTo(ConditionVerificationStatus.CONFIRMED));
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
