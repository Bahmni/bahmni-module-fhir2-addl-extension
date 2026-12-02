package org.bahmni.module.fhir2addlextension.api.translator.impl;

import lombok.extern.slf4j.Slf4j;
import org.bahmni.module.fhir2addlextension.api.translator.OrganizationReferenceTranslator;
import org.hl7.fhir.r4.model.Reference;
import org.openmrs.Location;
import org.openmrs.module.fhir2.FhirConstants;
import org.openmrs.module.fhir2.api.dao.FhirLocationDao;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.annotation.Nonnull;

import static org.openmrs.module.fhir2.api.translators.impl.ReferenceHandlingTranslator.getReferenceId;
import static org.openmrs.module.fhir2.api.translators.impl.ReferenceHandlingTranslator.getReferenceType;

@Slf4j
@Component
public class OrganizationReferenceTranslatorImpl implements OrganizationReferenceTranslator {
	
	private final FhirLocationDao locationDao;
	
	@Autowired
	public OrganizationReferenceTranslatorImpl(FhirLocationDao locationDao) {
		this.locationDao = locationDao;
	}
	
	@Override
	public Reference toFhirResource(@Nonnull Location location) {
		if (location == null || location.getRetired()) {
			return null;
		}
		return new Reference().setReference(FhirConstants.ORGANIZATION + "/" + location.getUuid())
		        .setType(FhirConstants.ORGANIZATION).setDisplay(getDisplay(location));
	}
	
	@Override
	public Location toOpenmrsType(@Nonnull Reference reference) {
		if (reference == null || !reference.hasReference()) {
			return null;
		}
		
		if (getReferenceType(reference).map(type -> !type.equals(FhirConstants.ORGANIZATION)).orElse(true)) {
			throw new IllegalArgumentException("Reference must be to an Organization");
		}
		
		return getReferenceId(reference).map(locationDao::get).orElse(null);
	}
	
	private String getDisplay(Location location) {
		String country = findCountry(location);
		return StringUtils.hasText(country) ? location.getName() + ", " + country : location.getName();
	}
	
	private String findCountry(Location location) {
		Location current = location;
		while (current != null) {
			if (StringUtils.hasText(current.getCountry())) {
				return current.getCountry();
			}
			current = current.getParentLocation();
		}
		return null;
	}
}
