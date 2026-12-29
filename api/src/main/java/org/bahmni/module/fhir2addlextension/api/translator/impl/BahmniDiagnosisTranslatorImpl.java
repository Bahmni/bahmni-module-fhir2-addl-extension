package org.bahmni.module.fhir2addlextension.api.translator.impl;

import org.hl7.fhir.r4.model.Condition;
import org.openmrs.Diagnosis;
import org.openmrs.module.fhir2.api.translators.impl.DiagnosisTranslatorImpl;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import javax.annotation.Nonnull;

/**
 * Extends the FHIR2 diagnosis translator so that an encounter-diagnosis Condition without a rank
 * can still be saved. OpenMRS core's DiagnosisValidator rejects a null rank, while FHIR2 only sets
 * the rank when the diagnosis-rank extension is present on the Condition (BAH-5322).
 */
@Component
@Primary
public class BahmniDiagnosisTranslatorImpl extends DiagnosisTranslatorImpl {
	
	/**
	 * OpenMRS diagnosis rank 1 means primary. Used when the client does not send a rank, because
	 * core requires one and the Bahmni clinical UI has no field to capture it.
	 */
	static final int DEFAULT_DIAGNOSIS_RANK = 1;
	
	@Override
	public Diagnosis toOpenmrsType(@Nonnull Diagnosis existingDiagnosis, @Nonnull Condition condition) {
		Diagnosis diagnosis = super.toOpenmrsType(existingDiagnosis, condition);
		if (diagnosis != null && diagnosis.getRank() == null) {
			diagnosis.setRank(DEFAULT_DIAGNOSIS_RANK);
		}
		return diagnosis;
	}
	
}
