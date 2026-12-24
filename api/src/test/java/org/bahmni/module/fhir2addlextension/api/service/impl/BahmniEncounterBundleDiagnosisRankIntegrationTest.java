/*
 * This Source Code Form is subject to the terms of the Mozilla Public License,
 * v. 2.0. If a copy of the MPL was not distributed with this file, You can
 * obtain one at http://mozilla.org/MPL/2.0/. OpenMRS is also distributed under
 * the terms of the Healthcare Disclaimer located at http://openmrs.org/license.
 *
 * Copyright (C) OpenMRS Inc. OpenMRS is a registered trademark and the OpenMRS
 * graphic logo is a trademark of OpenMRS Inc.
 */
package org.bahmni.module.fhir2addlextension.api.service.impl;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.instanceOf;
import static org.hamcrest.Matchers.notNullValue;

import org.bahmni.module.fhir2addlextension.api.BaseFhir2AddlContextSensitiveTest;
import org.bahmni.module.fhir2addlextension.api.service.EncounterBundleService;
import org.hl7.fhir.r4.model.Bundle;
import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.Coding;
import org.hl7.fhir.r4.model.Condition;
import org.hl7.fhir.r4.model.Encounter;
import org.hl7.fhir.r4.model.Period;
import org.hl7.fhir.r4.model.Reference;
import org.junit.Test;
import org.openmrs.Diagnosis;
import org.openmrs.api.context.Context;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Date;

/**
 * BAH-5322: the genuine, full end-to-end reproduction of the original 400. This goes through
 * exactly what the bug report hit - saving a consultation via the encounterBundle - by calling the
 * real, Spring-wired {@link EncounterBundleServiceImpl#create(Bundle)}, which dispatches to the
 * real FHIR2 {@code EncounterFhirResourceProvider}/{@code ConditionFhirResourceProvider} beans
 * through {@code FhirResourceHandlerImpl}'s reflection-based HAPI resource-provider invocation (no
 * mocks anywhere in this path).
 * <p>
 * The bundle contains exactly one {@code Encounter} entry (required by
 * {@code EncounterBundleValidatorImpl.validateBundleEntries}, which rejects a bundle without
 * exactly one Encounter entry) and one {@code Condition} entry (category
 * {@code encounter-diagnosis}, confirmed, no diagnosis-rank extension) that references the
 * Encounter entry via its {@code urn:uuid} fullUrl - exactly the placeholder-reference pattern
 * {@code EncounterBundleEntriesHelper.resolveReferences} rewrites once the Encounter entry has been
 * processed.
 */
public class BahmniEncounterBundleDiagnosisRankIntegrationTest extends BaseFhir2AddlContextSensitiveTest {
	
	// Standard OpenMRS test dataset (org/openmrs/include/standardTestDataset.xml).
	private static final String PATIENT_UUID = "da7f524f-27ce-4bb2-86d6-6d1d05312bd5"; // patient_id=2
	
	private static final String ENCOUNTER_TYPE_UUID = "61ae96f4-6afe-4351-b6f8-cd4fc383cce1"; // encounter_type_id=1
	
	private static final String LOCATION_UUID = "8d6c993e-c2cc-11de-8d13-0010c6dffd0f"; // location_id=1
	
	private static final String PROVIDER_UUID = "c2299800-cca9-11e0-9572-0800200c9a66"; // provider_id=1
	
	private static final String CONCEPT_UUID = "0cbe2ed3-cd5f-4f46-9459-26127c9265ab"; // concept_id=3
	
	private static final String ENCOUNTER_URN_UUID = "urn:uuid:bah-5322-encounter-0000-000000000001";
	
	private static final String CONDITION_URN_UUID = "urn:uuid:bah-5322-condition-0000-000000000001";
	
	private static final String VERIFICATION_STATUS_SYSTEM = "http://terminology.hl7.org/CodeSystem/condition-ver-status";
	
	private static final String ENCOUNTER_DIAGNOSIS_CATEGORY_SYSTEM = "http://terminology.hl7.org/CodeSystem/condition-category";
	
	@Autowired
	private EncounterBundleService encounterBundleService;
	
	@Test
	public void encounterBundleWithDiagnosisHavingNoRankExtension_savesSuccessfully_andPersistsRank1() {
		Bundle bundle = buildEncounterBundle();
		
		Bundle response = encounterBundleService.create(bundle);
		
		assertThat(response, notNullValue());
		assertThat(response.getEntry(), notNullValue());
		assertThat(response.getEntry().size(), equalTo(2));
		
		Bundle.BundleEntryComponent encounterResponseEntry = response.getEntry().get(0);
		assertThat(encounterResponseEntry.getResponse().getStatus(), equalTo("201"));
		assertThat(encounterResponseEntry.getResource(), instanceOf(Encounter.class));
		
		Bundle.BundleEntryComponent conditionResponseEntry = response.getEntry().get(1);
		assertThat(conditionResponseEntry.getResponse().getStatus(), equalTo("201"));
		assertThat(conditionResponseEntry.getResource(), instanceOf(Condition.class));
		Condition createdCondition = (Condition) conditionResponseEntry.getResource();
		
		Diagnosis persisted = Context.getDiagnosisService().getDiagnosisByUuid(createdCondition.getIdElement().getIdPart());
		assertThat("the Condition created through the real encounterBundle path must be backed by a persisted Diagnosis",
		    persisted, notNullValue());
		assertThat("rank must be defaulted to 1 (BahmniDiagnosisTranslatorImpl) and actually persisted, "
		        + "not rejected with the original BAH-5322 400 (rank: Cannot be empty or null)", persisted.getRank(),
		    equalTo(1));
	}
	
	private Bundle buildEncounterBundle() {
		Bundle bundle = new Bundle();
		bundle.setType(Bundle.BundleType.TRANSACTION);
		bundle.addEntry(buildEncounterEntry());
		bundle.addEntry(buildConditionEntry());
		return bundle;
	}
	
	private Bundle.BundleEntryComponent buildEncounterEntry() {
		Encounter encounter = new Encounter();
		encounter.setStatus(Encounter.EncounterStatus.INPROGRESS);
		encounter.setSubject(new Reference("Patient/" + PATIENT_UUID));
		encounter.addType(new CodeableConcept().addCoding(new Coding("http://fhir.openmrs.org/code-system/encounter-type",
		        ENCOUNTER_TYPE_UUID, null)));
		encounter.addLocation().setLocation(new Reference("Location/" + LOCATION_UUID));
		encounter.addParticipant().setIndividual(new Reference("Practitioner/" + PROVIDER_UUID));
		encounter.setPeriod(new Period().setStart(new Date()));
		
		Bundle.BundleEntryComponent entry = new Bundle.BundleEntryComponent();
		entry.setFullUrl(ENCOUNTER_URN_UUID);
		entry.setResource(encounter);
		entry.setRequest(new Bundle.BundleEntryRequestComponent().setMethod(Bundle.HTTPVerb.POST).setUrl("Encounter"));
		return entry;
	}
	
	private Bundle.BundleEntryComponent buildConditionEntry() {
		Condition condition = new Condition();
		condition.setSubject(new Reference("Patient/" + PATIENT_UUID));
		// Placeholder reference to the Encounter entry above - EncounterBundleEntriesHelper.resolveReferences
		// rewrites this to a real server-side Encounter/<uuid> reference once that entry is processed.
		condition.setEncounter(new Reference(ENCOUNTER_URN_UUID));
		condition.addCategory(new CodeableConcept().addCoding(new Coding(ENCOUNTER_DIAGNOSIS_CATEGORY_SYSTEM,
		        "encounter-diagnosis", null)));
		// No system: ConceptTranslatorImpl resolves a code-only coding directly as a concept uuid.
		condition.setCode(new CodeableConcept().addCoding(new Coding().setCode(CONCEPT_UUID)));
		condition.setVerificationStatus(new CodeableConcept().addCoding(new Coding(VERIFICATION_STATUS_SYSTEM, "confirmed",
		        null)));
		// Deliberately no diagnosis-rank extension - this is what the frontend actually sends today,
		// and what originally produced BAH-5322's 400.
		
		Bundle.BundleEntryComponent entry = new Bundle.BundleEntryComponent();
		entry.setFullUrl(CONDITION_URN_UUID);
		entry.setResource(condition);
		entry.setRequest(new Bundle.BundleEntryRequestComponent().setMethod(Bundle.HTTPVerb.POST).setUrl("Condition"));
		return entry;
	}
}
