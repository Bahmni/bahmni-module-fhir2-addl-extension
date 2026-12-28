package org.bahmni.module.fhir2addlextension.api.providers;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.sameInstance;
import static org.junit.Assert.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import ca.uhn.fhir.model.api.Include;
import ca.uhn.fhir.rest.api.SortSpec;
import ca.uhn.fhir.rest.param.DateRangeParam;
import ca.uhn.fhir.rest.param.ReferenceAndListParam;
import ca.uhn.fhir.rest.param.ReferenceOrListParam;
import ca.uhn.fhir.rest.param.ReferenceParam;
import ca.uhn.fhir.rest.param.TokenAndListParam;
import ca.uhn.fhir.rest.param.TokenOrListParam;
import ca.uhn.fhir.rest.server.exceptions.InvalidRequestException;
import org.bahmni.module.fhir2addlextension.api.search.MedicationRequestSearchGuard;
import org.bahmni.module.fhir2addlextension.api.search.param.BahmniMedicationRequestSearchParams;
import org.hl7.fhir.r4.model.MedicationRequest;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.openmrs.module.fhir2.api.FhirMedicationRequestService;

import java.util.Date;
import java.util.HashSet;

@RunWith(MockitoJUnitRunner.class)
public class BahmniMedicationRequestFhirR4ProviderTest {
	
	@Mock
	private FhirMedicationRequestService fhirMedicationRequestService;
	
	@InjectMocks
	private BahmniMedicationRequestFhirR4Provider provider;
	
	@Test
	public void createMedicationRequest_shouldDelegateToService() {
		MedicationRequest request = new MedicationRequest();
		MedicationRequest created = new MedicationRequest();
		created.setId("new-id");
		when(fhirMedicationRequestService.create(request)).thenReturn(created);
		
		provider.createMedicationRequest(request);
		
		verify(fhirMedicationRequestService).create(request);
	}
	
	@Test
	public void searchForMedicationRequestsWithLocation_shouldCallSearchService() {
		when(fhirMedicationRequestService.searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class)))
		    .thenReturn(null);

		provider.searchForMedicationRequestsWithLocation(scopedToPatient(), null, null, null, null, null, null, null, null, null,
		    null, null, new HashSet<>(), new HashSet<>(), null);

		verify(fhirMedicationRequestService).searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class));
	}
	
	@Test
	public void searchForMedicationRequestsWithLocation_shouldConvertEmptyIncludesToNull() {
		when(fhirMedicationRequestService.searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class)))
		    .thenReturn(null);

		provider.searchForMedicationRequestsWithLocation(scopedToPatient(), null, null, null, null, null, null, null, null, null,
		    null, null, new HashSet<>(), new HashSet<>(), null);

		verify(fhirMedicationRequestService).searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class));
	}
	
	@Test
	public void searchForMedicationRequestsWithLocation_shouldUsePatientWhenProvided() {
		ca.uhn.fhir.rest.param.ReferenceAndListParam patientRef = new ca.uhn.fhir.rest.param.ReferenceAndListParam()
		    .addAnd(new ca.uhn.fhir.rest.param.ReferenceOrListParam()
		        .add(new ca.uhn.fhir.rest.param.ReferenceParam("Patient", "pat-123")));

		when(fhirMedicationRequestService.searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class)))
		    .thenReturn(null);

		provider.searchForMedicationRequestsWithLocation(patientRef, null, null, null, null, null, null, null, null, null,
		    null, null, new HashSet<>(), new HashSet<>(), null);

		verify(fhirMedicationRequestService).searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class));
	}
	
	@Test
	public void searchForMedicationRequestsWithLocation_shouldPreferPatientOverSubject() {
		ca.uhn.fhir.rest.param.ReferenceAndListParam patientRef = new ca.uhn.fhir.rest.param.ReferenceAndListParam()
		    .addAnd(new ca.uhn.fhir.rest.param.ReferenceOrListParam()
		        .add(new ca.uhn.fhir.rest.param.ReferenceParam("Patient", "pat-123")));
		ca.uhn.fhir.rest.param.ReferenceAndListParam subjectRef = new ca.uhn.fhir.rest.param.ReferenceAndListParam()
		    .addAnd(new ca.uhn.fhir.rest.param.ReferenceOrListParam()
		        .add(new ca.uhn.fhir.rest.param.ReferenceParam("Patient", "sub-456")));

		when(fhirMedicationRequestService.searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class)))
		    .thenReturn(null);

		provider.searchForMedicationRequestsWithLocation(patientRef, subjectRef, null, null, null, null, null, null, null,
		    null, null, null, new HashSet<>(), new HashSet<>(), null);

		verify(fhirMedicationRequestService).searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class));
	}
	
	@Test
	public void searchForMedicationRequestsWithLocation_shouldUseSubjectWhenPatientNull() {
		ca.uhn.fhir.rest.param.ReferenceAndListParam subjectRef = new ca.uhn.fhir.rest.param.ReferenceAndListParam()
		    .addAnd(new ca.uhn.fhir.rest.param.ReferenceOrListParam()
		        .add(new ca.uhn.fhir.rest.param.ReferenceParam("Patient", "sub-456")));

		when(fhirMedicationRequestService.searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class)))
		    .thenReturn(null);

		provider.searchForMedicationRequestsWithLocation(null, subjectRef, null, null, null, null, null, null, null, null,
		    null, null, new HashSet<>(), new HashSet<>(), null);

		verify(fhirMedicationRequestService).searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class));
	}
	
	@Test
	public void searchForMedicationRequestsWithLocation_shouldPassLocationAndSort() {
		ca.uhn.fhir.rest.param.ReferenceAndListParam locationRef = new ca.uhn.fhir.rest.param.ReferenceAndListParam()
		    .addAnd(new ca.uhn.fhir.rest.param.ReferenceOrListParam()
		        .add(new ca.uhn.fhir.rest.param.ReferenceParam("Location", "loc-789")));
		ca.uhn.fhir.rest.api.SortSpec sort = new ca.uhn.fhir.rest.api.SortSpec("status");

		when(fhirMedicationRequestService.searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class)))
		    .thenReturn(null);

		provider.searchForMedicationRequestsWithLocation(null, null, null, null, null, null, null, null, null, locationRef,
		    null, null, new HashSet<>(), new HashSet<>(), sort);

		verify(fhirMedicationRequestService).searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class));
	}
	
	@Test
	public void searchForMedicationRequestsWithLocation_allParameters() {
		ca.uhn.fhir.rest.param.ReferenceAndListParam patientRef = new ca.uhn.fhir.rest.param.ReferenceAndListParam()
		    .addAnd(new ca.uhn.fhir.rest.param.ReferenceOrListParam()
		        .add(new ca.uhn.fhir.rest.param.ReferenceParam("Patient", "pat-all")));
		ca.uhn.fhir.rest.param.ReferenceAndListParam encounterRef = new ca.uhn.fhir.rest.param.ReferenceAndListParam()
		    .addAnd(new ca.uhn.fhir.rest.param.ReferenceOrListParam()
		        .add(new ca.uhn.fhir.rest.param.ReferenceParam("Encounter", "enc-all")));
		ca.uhn.fhir.rest.param.TokenAndListParam code = new ca.uhn.fhir.rest.param.TokenAndListParam()
		    .addAnd(new ca.uhn.fhir.rest.param.TokenOrListParam().add("code-all"));
		ca.uhn.fhir.rest.param.TokenAndListParam status = new ca.uhn.fhir.rest.param.TokenAndListParam()
		    .addAnd(new ca.uhn.fhir.rest.param.TokenOrListParam().add("active"));
		ca.uhn.fhir.rest.param.ReferenceAndListParam locationRef = new ca.uhn.fhir.rest.param.ReferenceAndListParam()
		    .addAnd(new ca.uhn.fhir.rest.param.ReferenceOrListParam()
		        .add(new ca.uhn.fhir.rest.param.ReferenceParam("Location", "loc-all")));

		when(fhirMedicationRequestService.searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class)))
		    .thenReturn(null);

		provider.searchForMedicationRequestsWithLocation(patientRef, null, encounterRef, code, null, null, status, null,
		    null, locationRef, null, null, new HashSet<>(), new HashSet<>(), null);

		verify(fhirMedicationRequestService).searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class));
	}
	
	@Test
	public void searchForMedicationRequestsWithLocation_onlySubject() {
		ca.uhn.fhir.rest.param.ReferenceAndListParam subjectRef = new ca.uhn.fhir.rest.param.ReferenceAndListParam()
		    .addAnd(new ca.uhn.fhir.rest.param.ReferenceOrListParam()
		        .add(new ca.uhn.fhir.rest.param.ReferenceParam("Patient", "pat-sub")));

		when(fhirMedicationRequestService.searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class)))
		    .thenReturn(null);

		provider.searchForMedicationRequestsWithLocation(null, subjectRef, null, null, null, null, null, null, null, null,
		    null, null, new HashSet<>(), new HashSet<>(), null);

		verify(fhirMedicationRequestService).searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class));
	}
	
	@Test
	public void searchForMedicationRequestsWithLocation_withRequester() {
		ca.uhn.fhir.rest.param.ReferenceAndListParam requesterRef = new ca.uhn.fhir.rest.param.ReferenceAndListParam()
		    .addAnd(new ca.uhn.fhir.rest.param.ReferenceOrListParam()
		        .add(new ca.uhn.fhir.rest.param.ReferenceParam("Practitioner", "prac-789")));

		when(fhirMedicationRequestService.searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class)))
		    .thenReturn(null);

		provider.searchForMedicationRequestsWithLocation(null, null, null, null, requesterRef, null, null, null, null, null,
		    null, null, new HashSet<>(), new HashSet<>(), null);

		verify(fhirMedicationRequestService).searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class));
	}
	
	@Test
	public void searchForMedicationRequestsWithLocation_withStatusAndFulfillerStatus() {
		ca.uhn.fhir.rest.param.TokenAndListParam status = new ca.uhn.fhir.rest.param.TokenAndListParam()
		    .addAnd(new ca.uhn.fhir.rest.param.TokenOrListParam().add("active"));
		ca.uhn.fhir.rest.param.TokenAndListParam fulfillerStatus = new ca.uhn.fhir.rest.param.TokenAndListParam()
		    .addAnd(new ca.uhn.fhir.rest.param.TokenOrListParam().add("in-progress"));

		when(fhirMedicationRequestService.searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class)))
		    .thenReturn(null);

		provider.searchForMedicationRequestsWithLocation(null, null, null, null, null, null, null, status, fulfillerStatus, null,
		    null, null, new HashSet<>(), new HashSet<>(), null);

		verify(fhirMedicationRequestService).searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class));
	}
	
	@Test
	public void searchForMedicationRequestsWithLocation_withMultipleLocationRefs() {
		ca.uhn.fhir.rest.param.ReferenceAndListParam multiLocationRef = new ca.uhn.fhir.rest.param.ReferenceAndListParam()
		    .addAnd(new ca.uhn.fhir.rest.param.ReferenceOrListParam()
		        .add(new ca.uhn.fhir.rest.param.ReferenceParam("Location", "loc-1"))
		        .add(new ca.uhn.fhir.rest.param.ReferenceParam("Location", "loc-2")));

		when(fhirMedicationRequestService.searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class)))
		    .thenReturn(null);

		provider.searchForMedicationRequestsWithLocation(null, null, null, null, null, null, null, null, null, multiLocationRef,
		    null, null, new HashSet<>(), new HashSet<>(), null);

		verify(fhirMedicationRequestService).searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class));
	}
	
	// ---- searches must be scoped to a patient, encounter, visit or _id (BAH-5406) ----
	
	private static ReferenceAndListParam ref(String type, String id) {
		return new ReferenceAndListParam().addAnd(new ReferenceOrListParam().add(new ReferenceParam(type, id)));
	}
	
	private static ReferenceAndListParam scopedToPatient() {
		return ref("Patient", "pat-1");
	}
	
	private void assertRejected(ReferenceAndListParam patient, ReferenceAndListParam subject,
	        ReferenceAndListParam encounter, TokenAndListParam code, ReferenceAndListParam requester, TokenAndListParam id,
	        TokenAndListParam status, ReferenceAndListParam location, ReferenceAndListParam visit,
	        DateRangeParam lastUpdated) {
		InvalidRequestException e = assertThrows(InvalidRequestException.class, () -> provider
		        .searchForMedicationRequestsWithLocation(patient, subject, encounter, code, requester, null, id, status,
		            null, location, visit, lastUpdated, new HashSet<>(), new HashSet<>(), null));

		assertThat(e.getMessage(), equalTo(MedicationRequestSearchGuard.MISSING_FILTER_MESSAGE));
		verifyNoInteractions(fhirMedicationRequestService);
	}
	
	@Test
	public void search_withoutAnyParameter_shouldBeRejectedWithoutQueryingTheService() {
		assertRejected(null, null, null, null, null, null, null, null, null, null);
	}
	
	@Test
	public void search_withAnyFilterParameter_shouldBeAccepted() {
		TokenAndListParam status = new TokenAndListParam().addAnd(new TokenOrListParam().add("active"));
		TokenAndListParam code = new TokenAndListParam().addAnd(new TokenOrListParam().add("code-1"));
		when(fhirMedicationRequestService.searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class)))
		    .thenReturn(null);

		// status, code, requester, location, _lastUpdated: none of them narrows to a patient, but each is a query parameter
		provider.searchForMedicationRequestsWithLocation(null, null, null, null, null, null, null, status, null, null,
		    null, null, new HashSet<>(), new HashSet<>(), null);
		provider.searchForMedicationRequestsWithLocation(null, null, null, code, null, null, null, null, null, null, null,
		    null, new HashSet<>(), new HashSet<>(), null);
		provider.searchForMedicationRequestsWithLocation(null, null, null, null, ref("Practitioner", "prac-1"), null,
		    null, null, null, null, null, null, new HashSet<>(), new HashSet<>(), null);
		provider.searchForMedicationRequestsWithLocation(null, null, null, null, null, null, null, null, null,
		    ref("Location", "loc-1"), null, null, new HashSet<>(), new HashSet<>(), null);
		provider.searchForMedicationRequestsWithLocation(null, null, null, null, null, null, null, null, null, null,
		    null, new DateRangeParam(new Date(), new Date()), new HashSet<>(), new HashSet<>(), null);

		verify(fhirMedicationRequestService, times(5)).searchForMedicationRequests(
		    any(BahmniMedicationRequestSearchParams.class));
	}
	
	@Test
	public void search_withOnlyIncludesAndSort_shouldBeRejectedBecauseTheyDoNotFilter() {
		HashSet<Include> includes = new HashSet<>();
		includes.add(new Include("MedicationRequest:" + MedicationRequest.SP_MEDICATION));
		HashSet<Include> revIncludes = new HashSet<>();
		revIncludes.add(new Include("MedicationDispense:prescription", true));

		InvalidRequestException e = assertThrows(InvalidRequestException.class, () -> provider
		        .searchForMedicationRequestsWithLocation(null, null, null, null, null, null, null, null, null, null,
		            null, null, includes, revIncludes, new SortSpec("status")));

		assertThat(e.getMessage(), equalTo(MedicationRequestSearchGuard.MISSING_FILTER_MESSAGE));
		verifyNoInteractions(fhirMedicationRequestService);
	}
	
	@Test
	public void search_withEmptyParameters_shouldBeRejected() {
		assertRejected(new ReferenceAndListParam(), new ReferenceAndListParam(), new ReferenceAndListParam(), null, null,
		    new TokenAndListParam(), null, null, new ReferenceAndListParam(), null);
	}
	
	private BahmniMedicationRequestSearchParams capturedSearchParams() {
		ArgumentCaptor<BahmniMedicationRequestSearchParams> captor = ArgumentCaptor
		        .forClass(BahmniMedicationRequestSearchParams.class);
		verify(fhirMedicationRequestService).searchForMedicationRequests(captor.capture());
		return captor.getValue();
	}
	
	@Test
	public void search_bySubject_shouldSearchByThatPatientReferenceAndPassTheDaoFilterCheck() {
		ReferenceAndListParam subject = ref("Patient", "sub-1");
		when(fhirMedicationRequestService.searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class)))
		    .thenReturn(null);

		provider.searchForMedicationRequestsWithLocation(null, subject, null, null, null, null, null, null, null, null,
		    null, null, new HashSet<>(), new HashSet<>(), null);

		BahmniMedicationRequestSearchParams params = capturedSearchParams();
		assertThat(params.getPatientReference(), sameInstance(subject));
		MedicationRequestSearchGuard.requireFilter(params.toSearchParameterMap());
	}
	
	@Test
	public void search_byId_shouldPassTheIdToTheServiceAndPassTheDaoFilterCheck() {
		TokenAndListParam id = new TokenAndListParam().addAnd(new TokenOrListParam().add("order-uuid"));
		when(fhirMedicationRequestService.searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class)))
		    .thenReturn(null);

		provider.searchForMedicationRequestsWithLocation(null, null, null, null, null, null, id, null, null, null, null,
		    null, new HashSet<>(), new HashSet<>(), null);

		BahmniMedicationRequestSearchParams params = capturedSearchParams();
		assertThat(params.getId(), sameInstance(id));
		MedicationRequestSearchGuard.requireFilter(params.toSearchParameterMap());
	}
	
	@Test
	public void search_withEachScopingParameter_shouldBeAccepted() {
		TokenAndListParam id = new TokenAndListParam().addAnd(new TokenOrListParam().add("order-uuid"));
		when(fhirMedicationRequestService.searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class)))
		    .thenReturn(null);

		// patient, subject, encounter, visit, _id
		provider.searchForMedicationRequestsWithLocation(scopedToPatient(), null, null, null, null, null, null, null, null,
		    null, null, null, new HashSet<>(), new HashSet<>(), null);
		provider.searchForMedicationRequestsWithLocation(null, ref("Patient", "sub-1"), null, null, null, null, null, null,
		    null, null, null, null, new HashSet<>(), new HashSet<>(), null);
		provider.searchForMedicationRequestsWithLocation(null, null, ref("Encounter", "enc-1"), null, null, null, null,
		    null, null, null, null, null, new HashSet<>(), new HashSet<>(), null);
		provider.searchForMedicationRequestsWithLocation(null, null, null, null, null, null, null, null, null, null,
		    ref("Visit", "visit-1"), null, new HashSet<>(), new HashSet<>(), null);
		provider.searchForMedicationRequestsWithLocation(null, null, null, null, null, null, id, null, null, null, null,
		    null, new HashSet<>(), new HashSet<>(), null);

		verify(fhirMedicationRequestService, times(5)).searchForMedicationRequests(
		    any(BahmniMedicationRequestSearchParams.class));
	}
}
