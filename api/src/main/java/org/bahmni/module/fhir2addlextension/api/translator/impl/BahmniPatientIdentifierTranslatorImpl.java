package org.bahmni.module.fhir2addlextension.api.translator.impl;

import javax.annotation.Nonnull;

import org.bahmni.module.fhir2addlextension.api.BahmniFhirConstants;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.Reference;
import org.openmrs.PatientIdentifier;
import org.openmrs.module.episodes.Episode;
import org.openmrs.module.episodes.service.EpisodeService;
import org.openmrs.module.fhir2.api.translators.impl.PatientIdentifierTranslatorImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Component
@Primary
public class BahmniPatientIdentifierTranslatorImpl extends PatientIdentifierTranslatorImpl {
	
	static final String EPISODE_OF_CARE = "EpisodeOfCare";
	
	private final EpisodeService episodeService;
	
	@Autowired
	public BahmniPatientIdentifierTranslatorImpl(EpisodeService episodeService) {
		this.episodeService = episodeService;
	}
	
	@Override
	public Identifier toFhirResource(@Nonnull PatientIdentifier identifier) {
		Identifier fhirIdentifier = super.toFhirResource(identifier);
		if (fhirIdentifier == null || identifier.getPatientProgram() == null) {
			return fhirIdentifier;
		}

		Episode episode = episodeService.getEpisodeForPatientProgram(identifier.getPatientProgram());
		if (episode != null) {
			fhirIdentifier.addExtension().setUrl(BahmniFhirConstants.FHIR_EXT_PATIENT_IDENTIFIER_EPISODE_OF_CARE)
			        .setValue(new Reference(EPISODE_OF_CARE + "/" + episode.getUuid()).setType(EPISODE_OF_CARE));
		}
		return fhirIdentifier;
	}
}
