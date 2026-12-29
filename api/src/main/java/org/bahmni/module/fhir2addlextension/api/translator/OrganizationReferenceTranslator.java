package org.bahmni.module.fhir2addlextension.api.translator;

import org.hl7.fhir.r4.model.Reference;
import org.openmrs.Location;
import org.openmrs.module.fhir2.api.translators.OpenmrsFhirTranslator;

import javax.annotation.Nonnull;

public interface OrganizationReferenceTranslator extends OpenmrsFhirTranslator<Location, Reference> {
	
	@Override
	Reference toFhirResource(@Nonnull Location location);
	
	@Override
	Location toOpenmrsType(@Nonnull Reference reference);
}
