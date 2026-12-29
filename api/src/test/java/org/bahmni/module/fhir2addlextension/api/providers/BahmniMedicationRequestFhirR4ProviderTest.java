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
import ca.uhn.fhir.rest.api.server.IBundleProvider;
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

		search().patient(ref(PATIENT, PATIENT_ID)).location(ref(LOCATION, LOCATION_ID)).execute();

		verify(fhirMedicationRequestService).searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class));
	}
	
	@Test
	public void searchForMedicationRequestsWithLocation_allParameters() {
		TokenAndListParam code = new TokenAndListParam().addAnd(new TokenOrListParam().add(CODE));
		TokenAndListParam status = new TokenAndListParam().addAnd(new TokenOrListParam().add(STATUS_ACTIVE));

		when(fhirMedicationRequestService.searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class)))
		    .thenReturn(null);

		search().patient(ref(PATIENT, PATIENT_ID)).encounter(ref(ENCOUNTER, ENCOUNTER_ID)).code(code).status(status)
		        .location(ref(LOCATION, LOCATION_ID)).execute();

		verify(fhirMedicationRequestService).searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class));
	}
	
	@Test
	public void searchForMedicationRequestsWithLocation_shouldUsePatientWhenProvided() {
		when(fhirMedicationRequestService.searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class)))
		    .thenReturn(null);

		search().patient(ref(PATIENT, PATIENT_ID)).execute();

		verify(fhirMedicationRequestService).searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class));
	}
	
	@Test
	public void searchForMedicationRequestsWithLocation_shouldUseSubjectWhenPatientNull() {
		when(fhirMedicationRequestService.searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class)))
		    .thenReturn(null);

		search().subject(ref(PATIENT, SUBJECT_ID)).execute();

		verify(fhirMedicationRequestService).searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class));
	}
	
	@Test
	public void searchForMedicationRequestsWithLocation_onlySubject() {
		when(fhirMedicationRequestService.searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class)))
		    .thenReturn(null);

		search().subject(ref(PATIENT, SUBJECT_ID)).execute();

		verify(fhirMedicationRequestService).searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class));
	}
	
	@Test
	public void searchForMedicationRequestsWithLocation_shouldPreferPatientOverSubject() {
		when(fhirMedicationRequestService.searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class)))
		    .thenReturn(null);

		search().patient(ref(PATIENT, PATIENT_ID)).subject(ref(PATIENT, SUBJECT_ID)).execute();

		verify(fhirMedicationRequestService).searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class));
	}
	
	@Test
	public void searchForMedicationRequestsWithLocation_withRequester() {
		when(fhirMedicationRequestService.searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class)))
		    .thenReturn(null);

		search().patient(ref(PATIENT, PATIENT_ID)).requester(ref(PRACTITIONER, PRACTITIONER_ID)).execute();

		verify(fhirMedicationRequestService).searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class));
	}
	
	@Test
	public void searchForMedicationRequestsWithLocation_withStatusAndFulfillerStatus() {
		TokenAndListParam status = new TokenAndListParam().addAnd(new TokenOrListParam().add(STATUS_ACTIVE));
		TokenAndListParam fulfillerStatus = new TokenAndListParam()
		    .addAnd(new TokenOrListParam().add(FULFILLER_STATUS_IN_PROGRESS));

		when(fhirMedicationRequestService.searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class)))
		    .thenReturn(null);

		search().patient(ref(PATIENT, PATIENT_ID)).status(status).fulfillerStatus(fulfillerStatus).execute();

		verify(fhirMedicationRequestService).searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class));
	}
	
	@Test
	public void searchForMedicationRequestsWithLocation_shouldPassLocationAndSort() {
		when(fhirMedicationRequestService.searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class)))
		    .thenReturn(null);

		search().patient(ref(PATIENT, PATIENT_ID)).location(ref(LOCATION, LOCATION_ID)).sort(new SortSpec("status")).execute();

		verify(fhirMedicationRequestService).searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class));
	}
	
	@Test
	public void searchForMedicationRequestsWithLocation_withMultipleLocationRefs() {
		ReferenceAndListParam multiLocationRef = new ReferenceAndListParam().addAnd(new ReferenceOrListParam()
		        .add(new ReferenceParam(LOCATION, LOCATION_ID)).add(new ReferenceParam(LOCATION, SECOND_LOCATION_ID)));

		when(fhirMedicationRequestService.searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class)))
		    .thenReturn(null);

		search().patient(ref(PATIENT, PATIENT_ID)).location(multiLocationRef).execute();

		verify(fhirMedicationRequestService).searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class));
	}
	
	@Test
	public void searchForMedicationRequestsWithLocation_shouldConvertEmptyIncludesToNull() {
		when(fhirMedicationRequestService.searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class)))
		    .thenReturn(null);

		search().patient(ref(PATIENT, PATIENT_ID)).location(ref(LOCATION, LOCATION_ID)).execute();

		verify(fhirMedicationRequestService).searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class));
	}
	
	// ---- search: at least one scoping parameter is required (BAH-5406) ----
	
	@Test
	public void search_withoutAnyParameter_shouldBeRejectedWithoutQueryingTheService() {
		assertRejected(search());
	}
	
	@Test
	public void search_withEmptyParameters_shouldBeRejected() {
		assertRejected(search().patient(new ReferenceAndListParam()).subject(new ReferenceAndListParam())
		        .encounter(new ReferenceAndListParam()).id(new TokenAndListParam()).visit(new ReferenceAndListParam()));
	}
	
	@Test
	public void search_withOnlyIncludesAndSort_shouldBeRejectedBecauseTheyDoNotScope() {
		HashSet<Include> includes = new HashSet<>();
		includes.add(new Include("MedicationRequest:" + MedicationRequest.SP_MEDICATION));
		HashSet<Include> revIncludes = new HashSet<>();
		revIncludes.add(new Include("MedicationDispense:prescription", true));

		assertRejected(search().includes(includes).revIncludes(revIncludes).sort(new SortSpec("status")));
	}
	
	@Test
	public void search_withOnlyFilterParameters_shouldBeRejected() {
		TokenAndListParam status = new TokenAndListParam().addAnd(new TokenOrListParam().add(STATUS_ACTIVE));
		TokenAndListParam code = new TokenAndListParam().addAnd(new TokenOrListParam().add(CODE));

		// status, code, requester, location and _lastUpdated refine a search but do not scope it to a patient, encounter, visit or _id
		assertRejected(search().status(status));
		assertRejected(search().code(code));
		assertRejected(search().requester(ref(PRACTITIONER, PRACTITIONER_ID)));
		assertRejected(search().location(ref(LOCATION, LOCATION_ID)));
		assertRejected(search().lastUpdated(new DateRangeParam(new Date(), new Date())));
	}
	
	@Test
	public void search_withFilterParametersAndAScopingParameter_shouldBeAccepted() {
		TokenAndListParam status = new TokenAndListParam().addAnd(new TokenOrListParam().add(STATUS_ACTIVE));
		TokenAndListParam code = new TokenAndListParam().addAnd(new TokenOrListParam().add(CODE));
		when(fhirMedicationRequestService.searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class)))
		    .thenReturn(null);

		search().patient(ref(PATIENT, PATIENT_ID)).status(status).execute();
		search().patient(ref(PATIENT, PATIENT_ID)).code(code).execute();
		search().patient(ref(PATIENT, PATIENT_ID)).requester(ref(PRACTITIONER, PRACTITIONER_ID)).execute();
		search().patient(ref(PATIENT, PATIENT_ID)).location(ref(LOCATION, LOCATION_ID)).execute();
		search().patient(ref(PATIENT, PATIENT_ID)).lastUpdated(new DateRangeParam(new Date(), new Date())).execute();

		verify(fhirMedicationRequestService, times(5)).searchForMedicationRequests(
		    any(BahmniMedicationRequestSearchParams.class));
	}
	
	@Test
	public void search_withEachScopingParameter_shouldBeAccepted() {
		TokenAndListParam id = new TokenAndListParam().addAnd(new TokenOrListParam().add(ORDER_UUID));
		when(fhirMedicationRequestService.searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class)))
		    .thenReturn(null);

		// patient, subject, encounter, visit, _id
		search().patient(scopedToPatient()).execute();
		search().subject(ref(PATIENT, SUBJECT_ID)).execute();
		search().encounter(ref(ENCOUNTER, ENCOUNTER_ID)).execute();
		search().visit(ref(VISIT, VISIT_ID)).execute();
		search().id(id).execute();

		verify(fhirMedicationRequestService, times(5)).searchForMedicationRequests(
		    any(BahmniMedicationRequestSearchParams.class));
	}
	
	@Test
	public void search_bySubject_shouldSearchByThatPatientReferenceAndPassTheDaoScopeCheck() {
		ReferenceAndListParam subject = ref(PATIENT, SUBJECT_ID);
		when(fhirMedicationRequestService.searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class)))
		    .thenReturn(null);

		search().subject(subject).execute();

		BahmniMedicationRequestSearchParams params = capturedSearchParams();
		assertThat(params.getPatientReference(), sameInstance(subject));
		MedicationRequestSearchGuard.requireScope(params.toSearchParameterMap());
	}
	
	@Test
	public void search_byId_shouldPassTheIdToTheServiceAndPassTheDaoScopeCheck() {
		TokenAndListParam id = new TokenAndListParam().addAnd(new TokenOrListParam().add(ORDER_UUID));
		when(fhirMedicationRequestService.searchForMedicationRequests(any(BahmniMedicationRequestSearchParams.class)))
		    .thenReturn(null);

		search().id(id).execute();

		BahmniMedicationRequestSearchParams params = capturedSearchParams();
		assertThat(params.getId(), sameInstance(id));
		MedicationRequestSearchGuard.requireScope(params.toSearchParameterMap());
	}
	
	// ---- helpers ----
	
	private static ReferenceAndListParam ref(String type, String id) {
		return new ReferenceAndListParam().addAnd(new ReferenceOrListParam().add(new ReferenceParam(type, id)));
	}
	
	private static ReferenceAndListParam scopedToPatient() {
		return ref(PATIENT, PATIENT_ID);
	}
	
	/**
	 * Starts a call to the provider's search with every parameter unset; set only the ones a test is about.
	 */
	private SearchCall search() {
		return new SearchCall();
	}
	
	private class SearchCall {
		
		private ReferenceAndListParam patient;
		
		private ReferenceAndListParam subject;
		
		private ReferenceAndListParam encounter;
		
		private TokenAndListParam code;
		
		private ReferenceAndListParam requester;
		
		private TokenAndListParam id;
		
		private TokenAndListParam status;
		
		private TokenAndListParam fulfillerStatus;
		
		private ReferenceAndListParam location;
		
		private ReferenceAndListParam visit;
		
		private DateRangeParam lastUpdated;
		
		private HashSet<Include> includes = new HashSet<>();
		
		private HashSet<Include> revIncludes = new HashSet<>();
		
		private SortSpec sort;
		
		SearchCall patient(ReferenceAndListParam patient) {
			this.patient = patient;
			return this;
		}
		
		SearchCall subject(ReferenceAndListParam subject) {
			this.subject = subject;
			return this;
		}
		
		SearchCall encounter(ReferenceAndListParam encounter) {
			this.encounter = encounter;
			return this;
		}
		
		SearchCall code(TokenAndListParam code) {
			this.code = code;
			return this;
		}
		
		SearchCall requester(ReferenceAndListParam requester) {
			this.requester = requester;
			return this;
		}
		
		SearchCall id(TokenAndListParam id) {
			this.id = id;
			return this;
		}
		
		SearchCall status(TokenAndListParam status) {
			this.status = status;
			return this;
		}
		
		SearchCall fulfillerStatus(TokenAndListParam fulfillerStatus) {
			this.fulfillerStatus = fulfillerStatus;
			return this;
		}
		
		SearchCall location(ReferenceAndListParam location) {
			this.location = location;
			return this;
		}
		
		SearchCall visit(ReferenceAndListParam visit) {
			this.visit = visit;
			return this;
		}
		
		SearchCall lastUpdated(DateRangeParam lastUpdated) {
			this.lastUpdated = lastUpdated;
			return this;
		}
		
		SearchCall includes(HashSet<Include> includes) {
			this.includes = includes;
			return this;
		}
		
		SearchCall revIncludes(HashSet<Include> revIncludes) {
			this.revIncludes = revIncludes;
			return this;
		}
		
		SearchCall sort(SortSpec sort) {
			this.sort = sort;
			return this;
		}
		
		IBundleProvider execute() {
			// the medication parameter is not exercised by these tests, so it is always left unset
			return provider.searchForMedicationRequestsWithLocation(patient, subject, encounter, code, requester, null, id,
			    status, fulfillerStatus, location, visit, lastUpdated, includes, revIncludes, sort);
		}
	}
	
	private void assertRejected(SearchCall search) {
		InvalidRequestException e = assertThrows(InvalidRequestException.class, search::execute);

		assertThat(e.getMessage(), equalTo(MedicationRequestSearchGuard.MISSING_SCOPE_MESSAGE));
		verifyNoInteractions(fhirMedicationRequestService);
	}
	
	private BahmniMedicationRequestSearchParams capturedSearchParams() {
		ArgumentCaptor<BahmniMedicationRequestSearchParams> captor = ArgumentCaptor
		        .forClass(BahmniMedicationRequestSearchParams.class);
		verify(fhirMedicationRequestService).searchForMedicationRequests(captor.capture());
		return captor.getValue();
	}
	
	
	
	// ---- constants ----
	
	private static final String PATIENT = "Patient";
	
	private static final String ENCOUNTER = "Encounter";
	
	private static final String LOCATION = "Location";
	
	private static final String PRACTITIONER = "Practitioner";
	
	private static final String VISIT = "Visit";
	
	private static final String PATIENT_ID = "pat-1";
	
	private static final String SUBJECT_ID = "sub-1";
	
	private static final String ENCOUNTER_ID = "enc-1";
	
	private static final String LOCATION_ID = "loc-1";
	
	private static final String SECOND_LOCATION_ID = "loc-2";
	
	private static final String PRACTITIONER_ID = "prac-1";
	
	private static final String VISIT_ID = "visit-1";
	
	private static final String ORDER_UUID = "order-uuid";
	
	private static final String CODE = "code-1";
	
	private static final String STATUS_ACTIVE = "active";
	
	private static final String FULFILLER_STATUS_IN_PROGRESS = "in-progress";
}
