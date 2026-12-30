package org.bahmni.module.fhir2addlextension.api.search;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.Assert.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.model.api.Include;
import ca.uhn.fhir.rest.api.QualifiedParamList;
import ca.uhn.fhir.rest.api.SortSpec;
import ca.uhn.fhir.rest.param.DateRangeParam;
import ca.uhn.fhir.rest.param.ReferenceAndListParam;
import ca.uhn.fhir.rest.param.ReferenceOrListParam;
import ca.uhn.fhir.rest.param.ReferenceParam;
import ca.uhn.fhir.rest.param.TokenAndListParam;
import ca.uhn.fhir.rest.param.TokenOrListParam;
import ca.uhn.fhir.rest.server.exceptions.InvalidRequestException;
import org.bahmni.module.fhir2addlextension.api.search.param.BahmniMedicationRequestSearchParams;
import org.junit.Test;
import org.openmrs.module.fhir2.FhirConstants;
import org.openmrs.module.fhir2.api.FhirMedicationRequestService;
import org.openmrs.module.fhir2.api.search.SearchQueryIncludeImpl;
import org.openmrs.module.fhir2.api.search.param.SearchParameterMap;

import org.springframework.test.util.ReflectionTestUtils;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * BAH-5406. The DAO checks the {@link SearchParameterMap} that fhir2 builds, which always carries
 * extra entries (includes, flags such as _exactTotal) even for a request without any query
 * parameter. These tests build the map the same way the real request does, instead of a hand-made
 * empty one.
 */
public class MedicationRequestSearchGuardTest {
	
	private static ReferenceAndListParam ref(String type, String id) {
		return new ReferenceAndListParam().addAnd(new ReferenceOrListParam().add(new ReferenceParam(type, id)));
	}
	
	private static TokenAndListParam token(String value) {
		return new TokenAndListParam().addAnd(new TokenOrListParam().add(value));
	}
	
	private static ReferenceAndListParam parsedReference(String name, String qualifier, String value) {
		ReferenceAndListParam param = new ReferenceAndListParam();
		param.setValuesAsQueryTokens(FhirContext.forR4Cached(), name, Collections
		        .singletonList(qualifier == null ? QualifiedParamList.singleton(value) : QualifiedParamList.singleton(
		            qualifier, value)));
		return param;
	}
	
	private static TokenAndListParam parsedToken(String name, String qualifier, String value) {
		TokenAndListParam param = new TokenAndListParam();
		param.setValuesAsQueryTokens(FhirContext.forR4Cached(), name, Collections
		        .singletonList(qualifier == null ? QualifiedParamList.singleton(value) : QualifiedParamList.singleton(
		            qualifier, value)));
		return param;
	}
	
	private static SearchParameterMap mapOf(ReferenceAndListParam patient, ReferenceAndListParam encounter,
	        TokenAndListParam code, TokenAndListParam id, TokenAndListParam status, ReferenceAndListParam location,
	        ReferenceAndListParam visit, DateRangeParam lastUpdated, Set<Include> includes, Set<Include> revIncludes,
	        SortSpec sort) {
		return new BahmniMedicationRequestSearchParams(patient, encounter, code, null, null, id, status, null, location,
		        visit, lastUpdated, includes, revIncludes, sort).toSearchParameterMap();
	}
	
	@Test
	public void requireScope_shouldRejectTheMapOfARequestWithoutQueryParameters() {
		SearchParameterMap noParams = mapOf(null, null, null, null, null, null, null, null, null, null, null);

		InvalidRequestException e = assertThrows(InvalidRequestException.class,
		    () -> MedicationRequestSearchGuard.requireScope(noParams));

		assertThat(e.getMessage(), equalTo(MedicationRequestSearchGuard.MISSING_SCOPE_MESSAGE));
	}
	
	@Test
	public void requireScope_shouldRejectScopeParametersThatCarryNoValue() {
		// HAPI binds ?patient= to a reference with a blank value, and ?patient:missing=false to one that only has
		// the missing flag set; both are non-empty parameters that scope nothing
		List<SearchParameterMap> maps = Arrays.asList(
		    mapOf(parsedReference("patient", null, ""), null, null, null, null, null, null, null, null, null, null),
		    mapOf(null, parsedReference("encounter", null, ""), null, null, null, null, null, null, null, null, null),
		    mapOf(null, null, null, null, null, null, parsedReference("visit", null, ""), null, null, null, null),
		    mapOf(null, null, null, parsedToken("_id", null, ""), null, null, null, null, null, null, null),
		    mapOf(parsedReference("patient", ":missing", "false"), null, null, null, null, null, null, null, null, null,
		        null),
		    mapOf(parsedReference("patient", ":missing", "true"), null, null, null, null, null, null, null, null, null,
		        null),
		    mapOf(null, null, null, parsedToken("_id", ":missing", "false"), null, null, null, null, null, null, null));
		
		for (SearchParameterMap map : maps) {
			assertThrows(InvalidRequestException.class, () -> MedicationRequestSearchGuard.requireScope(map));
		}
		assertThrows(InvalidRequestException.class, () -> MedicationRequestSearchGuard.requireScope(
		    parsedReference("patient", null, ""), parsedToken("_id", ":missing", "false")));
	}
	
	@Test
	public void requireScope_shouldAcceptReferencesWithAnIdInTheSupportedForms() {
		MedicationRequestSearchGuard.requireScope(mapOf(parsedReference("patient", null, "abc"), null, null, null, null,
		    null, null, null, null, null, null));
		MedicationRequestSearchGuard.requireScope(mapOf(parsedReference("patient", null, "Patient/abc"), null, null, null,
		    null, null, null, null, null, null, null));
		MedicationRequestSearchGuard.requireScope(mapOf(parsedReference("patient", ".identifier", "12345"), null, null,
		    null, null, null, null, null, null, null, null));
		MedicationRequestSearchGuard.requireScope(mapOf(null, null, null, parsedToken("_id", null, "abc"), null, null, null,
		    null, null, null, null));
	}
	
	@Test
	public void isRunByFhir2IncludeSearch_shouldBeFalseForADirectCall() {
		assertThat(MedicationRequestSearchGuard.isRunByFhir2IncludeSearch(), equalTo(false));
	}
	
	@Test
	public void isRunByFhir2IncludeSearch_shouldBeTrueForTheSearchesFhir2RunsToResolveRevIncludes() {
		FhirMedicationRequestService service = mock(FhirMedicationRequestService.class);
		boolean[] seen = new boolean[1];
		when(service.searchForMedicationRequests(any())).thenAnswer(invocation -> {
			seen[0] = MedicationRequestSearchGuard.isRunByFhir2IncludeSearch();
			return null;
		});
		MedicationRevIncludeSearch include = new MedicationRevIncludeSearch();
		ReflectionTestUtils.setField(include, "medicationRequestService", service);
		
		include.resolveMedicationRevInclude();
		
		assertThat(seen[0], equalTo(true));
	}
	
	@Test
	public void requireScope_shouldRejectAMapWithOnlyIncludesAndSort() {
		Set<Include> includes = new HashSet<>(Collections.singleton(new Include("MedicationRequest:medication")));
		Set<Include> revIncludes = new HashSet<>(Collections.singleton(new Include("MedicationDispense:prescription", true)));
		SearchParameterMap map = mapOf(null, null, null, null, null, null, null, null, includes, revIncludes,
		    new SortSpec("status"));

		assertThrows(InvalidRequestException.class, () -> MedicationRequestSearchGuard.requireScope(map));
	}
	
	@Test
	public void requireScope_shouldRejectAMapWhoseParametersHaveNoValue() {
		SearchParameterMap map = mapOf(new ReferenceAndListParam(), new ReferenceAndListParam(), new TokenAndListParam(),
		    new TokenAndListParam(), new TokenAndListParam(), new ReferenceAndListParam(), new ReferenceAndListParam(),
		    new DateRangeParam(), null, null, null);

		assertThrows(InvalidRequestException.class, () -> MedicationRequestSearchGuard.requireScope(map));
	}
	
	@Test
	public void requireScope_shouldRejectAMapWhoseOnlyEntriesAreNotSearchParameters() {
		SearchParameterMap map = new SearchParameterMap().addParameter(FhirConstants.EXACT_TOTAL_SEARCH_PARAMETER, true);

		assertThrows(InvalidRequestException.class, () -> MedicationRequestSearchGuard.requireScope(map));
	}
	
	@Test
	public void requireScope_shouldAcceptEachScopingParameter() {
		MedicationRequestSearchGuard.requireScope(mapOf(ref("Patient", "p"), null, null, null, null, null, null, null, null,
		    null, null));
		MedicationRequestSearchGuard.requireScope(mapOf(null, ref("Encounter", "e"), null, null, null, null, null, null,
		    null, null, null));
		MedicationRequestSearchGuard.requireScope(mapOf(null, null, null, token("uuid"), null, null, null, null, null, null,
		    null));
		MedicationRequestSearchGuard.requireScope(mapOf(null, null, null, null, null, null, ref("Visit", "v"), null, null,
		    null, null));
	}
	
	@Test
	public void requireScope_shouldRejectAFilterThatIsNotScopedToAPatientEncounterVisitOrId() {
		SearchParameterMap code = mapOf(null, null, token("c"), null, null, null, null, null, null, null, null);
		SearchParameterMap status = mapOf(null, null, null, null, token("active"), null, null, null, null, null, null);
		SearchParameterMap location = mapOf(null, null, null, null, null, ref("Location", "l"), null, null, null, null,
		    null);
		SearchParameterMap lastUpdated = mapOf(null, null, null, null, null, null, null, new DateRangeParam(new Date(0),
		        new Date()), null, null, null);

		for (SearchParameterMap map : new SearchParameterMap[] { code, status, location, lastUpdated }) {
			InvalidRequestException e = assertThrows(InvalidRequestException.class,
			    () -> MedicationRequestSearchGuard.requireScope(map));
			assertThat(e.getMessage(), equalTo(MedicationRequestSearchGuard.MISSING_SCOPE_MESSAGE));
		}
	}
	
	@Test
	public void requireScope_shouldAcceptAFilterTogetherWithAScopingParameter() {
		MedicationRequestSearchGuard.requireScope(mapOf(ref("Patient", "p"), null, token("c"), null, token("active"),
		    ref("Location", "l"), null, new DateRangeParam(new Date(0), new Date()), null, null, null));
	}
	
	@Test
	public void requireScope_shouldAcceptAFilterTogetherWithIncludesAndSort() {
		Set<Include> includes = new HashSet<>(Collections.singleton(new Include("MedicationRequest:medication")));

		MedicationRequestSearchGuard.requireScope(mapOf(ref("Patient", "p"), null, null, null, null, null, null, null,
		    includes, null, new SortSpec("status")));
	}
	
	@Test
	public void requireScope_withIndividualParameters_shouldRejectWhenNoneHasAValue() {
		assertThrows(InvalidRequestException.class, () -> MedicationRequestSearchGuard.requireScope((Object) null, null,
		    new ReferenceAndListParam(), new DateRangeParam()));
	}
	
	@Test
	public void requireScope_withIndividualParameters_shouldAcceptWhenOneHasAValue() {
		MedicationRequestSearchGuard.requireScope(null, new ReferenceAndListParam(), ref("Patient", "p"));
	}
	
	private static class MedicationRevIncludeSearch extends SearchQueryIncludeImpl {
		
		void resolveMedicationRevInclude() {
			handleMedicationReverseInclude(ref("Medication", "m"), "MedicationRequest", new HashSet<>(), new HashSet<>());
		}
	}
}
