package org.bahmni.module.fhir2addlextension.api.translator.impl;

import org.hl7.fhir.r4.model.Reference;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.openmrs.Location;
import org.openmrs.module.fhir2.api.dao.FhirLocationDao;

import java.util.UUID;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.Assert.assertThrows;
import static org.mockito.Mockito.when;

@RunWith(MockitoJUnitRunner.class)
public class OrganizationReferenceTranslatorImplTest {
	
	@Mock
	private FhirLocationDao locationDao;
	
	private OrganizationReferenceTranslatorImpl translator;
	
	@Before
	public void setup() {
		translator = new OrganizationReferenceTranslatorImpl(locationDao);
	}
	
	@Test
	public void toFhirResource_shouldCreateOrganizationReferenceWithNameAndCountry() {
		Location clinic = clinic("Nairobi Clinic");
		clinic.setCountry("Kenya");
		
		Reference reference = translator.toFhirResource(clinic);
		
		assertThat(reference.getReference(), equalTo("Organization/" + clinic.getUuid()));
		assertThat(reference.getType(), equalTo("Organization"));
		assertThat(reference.getDisplay(), equalTo("Nairobi Clinic, Kenya"));
	}
	
	@Test
	public void toFhirResource_shouldTakeCountryFromNearestAncestorWhenLocationHasNone() {
		Location country = new Location();
		country.setCountry("Kenya");
		Location region = new Location();
		region.setParentLocation(country);
		Location clinic = clinic("Nairobi Clinic");
		clinic.setParentLocation(region);
		
		assertThat(translator.toFhirResource(clinic).getDisplay(), equalTo("Nairobi Clinic, Kenya"));
	}
	
	@Test
	public void toFhirResource_shouldUseOwnCountryBeforeParentCountry() {
		Location parent = new Location();
		parent.setCountry("Kenya");
		Location clinic = clinic("Goa Clinic");
		clinic.setCountry("India");
		clinic.setParentLocation(parent);
		
		assertThat(translator.toFhirResource(clinic).getDisplay(), equalTo("Goa Clinic, India"));
	}
	
	@Test
	public void toFhirResource_shouldUseOnlyNameWhenNoCountryIsAvailable() {
		assertThat(translator.toFhirResource(clinic("Nairobi Clinic")).getDisplay(), equalTo("Nairobi Clinic"));
	}
	
	@Test
	public void toFhirResource_shouldIgnoreBlankCountry() {
		Location clinic = clinic("Nairobi Clinic");
		clinic.setCountry("  ");
		
		assertThat(translator.toFhirResource(clinic).getDisplay(), equalTo("Nairobi Clinic"));
	}
	
	@Test
	public void toFhirResource_shouldReturnNullForNullLocation() {
		assertThat(translator.toFhirResource(null), nullValue());
	}
	
	@Test
	public void toFhirResource_shouldReturnNullForRetiredLocation() {
		Location clinic = clinic("Old Clinic");
		clinic.setRetired(true);
		
		assertThat(translator.toFhirResource(clinic), nullValue());
	}
	
	@Test
	public void toOpenmrsType_shouldFindLocationByReferenceId() {
		Location clinic = clinic("Nairobi Clinic");
		when(locationDao.get(clinic.getUuid())).thenReturn(clinic);
		
		Location result = translator.toOpenmrsType(new Reference("Organization/" + clinic.getUuid()));
		
		assertThat(result, equalTo(clinic));
	}
	
	@Test
	public void toOpenmrsType_shouldReturnNullForUnknownUuid() {
		when(locationDao.get("unknown")).thenReturn(null);
		
		assertThat(translator.toOpenmrsType(new Reference("Organization/unknown")), nullValue());
	}
	
	@Test
	public void toOpenmrsType_shouldReturnNullForNullOrEmptyReference() {
		assertThat(translator.toOpenmrsType(null), nullValue());
		assertThat(translator.toOpenmrsType(new Reference()), nullValue());
	}
	
	@Test
	public void toOpenmrsType_shouldRejectReferenceToAnotherResourceType() {
		assertThrows(IllegalArgumentException.class,
		    () -> translator.toOpenmrsType(new Reference("Location/" + UUID.randomUUID())));
	}
	
	private Location clinic(String name) {
		Location location = new Location();
		location.setUuid(UUID.randomUUID().toString());
		location.setName(name);
		return location;
	}
}
