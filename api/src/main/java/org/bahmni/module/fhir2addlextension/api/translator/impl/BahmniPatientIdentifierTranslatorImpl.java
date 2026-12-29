package org.bahmni.module.fhir2addlextension.api.translator.impl;

import javax.annotation.Nonnull;

import org.bahmni.module.fhir2addlextension.api.BahmniFhirConstants;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.StringType;
import org.openmrs.PatientIdentifier;
import org.openmrs.module.fhir2.api.translators.impl.PatientIdentifierTranslatorImpl;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Component
@Primary
public class BahmniPatientIdentifierTranslatorImpl extends PatientIdentifierTranslatorImpl {
	
	@Override
	public Identifier toFhirResource(@Nonnull PatientIdentifier identifier) {
		Identifier fhirIdentifier = super.toFhirResource(identifier);
		if (fhirIdentifier != null && identifier.getPatientProgram() != null) {
			fhirIdentifier.addExtension(BahmniFhirConstants.FHIR_EXT_PATIENT_IDENTIFIER_PROGRAM_REFERENCE, new StringType(
			        identifier.getPatientProgram().getUuid()));
		}
		return fhirIdentifier;
	}
}
