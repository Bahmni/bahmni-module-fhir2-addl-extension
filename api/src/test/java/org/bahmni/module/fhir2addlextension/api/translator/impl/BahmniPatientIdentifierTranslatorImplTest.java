package org.bahmni.module.fhir2addlextension.api.translator.impl;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.notNullValue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.bahmni.module.fhir2addlextension.api.BahmniFhirConstants;
import org.hl7.fhir.r4.model.Extension;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.Reference;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.openmrs.PatientIdentifier;
import org.openmrs.PatientProgram;
import org.openmrs.module.episodes.Episode;
import org.openmrs.module.episodes.service.EpisodeService;

@RunWith(MockitoJUnitRunner.class)
public class BahmniPatientIdentifierTranslatorImplTest {
	
	@Mock
	private EpisodeService episodeService;
	
	private BahmniPatientIdentifierTranslatorImpl translator;
	
	@Before
	public void setup() {
		translator = new BahmniPatientIdentifierTranslatorImpl(episodeService);
	}
	
	private PatientIdentifier identifier(PatientProgram patientProgram) {
		PatientIdentifier identifier = new PatientIdentifier();
		identifier.setIdentifier("AB0001");
		identifier.setPatientProgram(patientProgram);
		return identifier;
	}
	
	@Test
	public void toFhirResource_shouldAddEpisodeOfCareReferenceExtension() {
		PatientProgram patientProgram = new PatientProgram();
		Episode episode = new Episode();
		episode.setUuid("episode-uuid");
		when(episodeService.getEpisodeForPatientProgram(patientProgram)).thenReturn(episode);
		
		Identifier result = translator.toFhirResource(identifier(patientProgram));
		
		assertThat(result.getValue(), equalTo("AB0001"));
		Extension extension = result.getExtensionByUrl(BahmniFhirConstants.FHIR_EXT_PATIENT_IDENTIFIER_EPISODE_OF_CARE);
		assertThat(extension, notNullValue());
		Reference reference = (Reference) extension.getValue();
		assertThat(reference.getReference(), equalTo("EpisodeOfCare/episode-uuid"));
		assertThat(reference.getType(), equalTo("EpisodeOfCare"));
	}
	
	@Test
	public void toFhirResource_shouldNotAddExtensionWhenIdentifierHasNoPatientProgram() {
		Identifier result = translator.toFhirResource(identifier(null));
		
		assertThat(result.hasExtension(BahmniFhirConstants.FHIR_EXT_PATIENT_IDENTIFIER_EPISODE_OF_CARE), equalTo(false));
		verify(episodeService, never()).getEpisodeForPatientProgram(org.mockito.ArgumentMatchers.any());
	}
	
	@Test
	public void toFhirResource_shouldNotAddExtensionWhenPatientProgramHasNoEpisode() {
		PatientProgram patientProgram = new PatientProgram();
		when(episodeService.getEpisodeForPatientProgram(patientProgram)).thenReturn(null);
		
		Identifier result = translator.toFhirResource(identifier(patientProgram));
		
		assertThat(result.hasExtension(BahmniFhirConstants.FHIR_EXT_PATIENT_IDENTIFIER_EPISODE_OF_CARE), equalTo(false));
	}
	
	@Test
	public void toFhirResource_shouldReturnNullForVoidedIdentifier() {
		PatientIdentifier identifier = identifier(new PatientProgram());
		identifier.setVoided(true);
		
		assertThat(translator.toFhirResource(identifier), nullValue());
		verify(episodeService, never()).getEpisodeForPatientProgram(org.mockito.ArgumentMatchers.any());
	}
}
