package org.bahmni.module.fhir2addlextension.api.search;

import ca.uhn.fhir.rest.param.BaseAndListParam;
import ca.uhn.fhir.rest.param.DateRangeParam;
import ca.uhn.fhir.rest.server.exceptions.InvalidRequestException;
import org.openmrs.module.fhir2.FhirConstants;
import org.openmrs.module.fhir2.api.search.param.PropParam;
import org.openmrs.module.fhir2.api.search.param.SearchParameterMap;

import java.util.List;
import java.util.Map;

/**
 * Rejects MedicationRequest searches that carry no search parameter at all: without one, the search
 * returns the medication requests of every patient and visit (BAH-5406). <br/>
 * Only parameters that filter the result count. {@code _include}, {@code _revinclude},
 * {@code _sort} and {@code _count} do not narrow the result, so a request made only of them is
 * still rejected. <br/>
 * In FHIR R4 {@code patient} and {@code subject} are the same search parameter for
 * MedicationRequest, so either counts (the provider folds {@code subject} into the patient
 * reference before building the search parameters).
 */
public final class MedicationRequestSearchGuard {
	
	public static final String MISSING_FILTER_MESSAGE = "At least one search parameter (for example 'patient', 'encounter', 'visit' or '_id') is required to search MedicationRequest";
	
	private MedicationRequestSearchGuard() {
	}
	
	/**
	 * Used at the REST boundary, where the individual search parameters are still available. Pass
	 * every filtering parameter; do not pass includes or sort.
	 * 
	 * @throws InvalidRequestException (HTTP 400) when none of the parameters carries a value
	 */
	public static void requireFilter(Object... filterParams) {
		for (Object param : filterParams) {
			if (hasValue(param)) {
				return;
			}
		}
		throw new InvalidRequestException(MISSING_FILTER_MESSAGE);
	}
	
	/**
	 * Used by the DAO, which only sees the already translated {@link SearchParameterMap}.
	 * 
	 * @throws InvalidRequestException (HTTP 400) when the map holds no filtering parameter with a
	 *             value
	 */
	public static void requireFilter(SearchParameterMap theParams) {
		for (Map.Entry<String, List<PropParam<?>>> entry : theParams.getParameters()) {
			if (isNotAFilter(entry.getKey())) {
				continue;
			}
			for (PropParam<?> propParam : entry.getValue()) {
				if (hasValue(propParam.getParam())) {
					return;
				}
			}
		}
		throw new InvalidRequestException(MISSING_FILTER_MESSAGE);
	}
	
	private static boolean isNotAFilter(String handler) {
		return FhirConstants.INCLUDE_SEARCH_HANDLER.equals(handler)
		        || FhirConstants.REVERSE_INCLUDE_SEARCH_HANDLER.equals(handler);
	}
	
	private static boolean hasValue(Object param) {
		if (param instanceof BaseAndListParam) {
			return !((BaseAndListParam<?>) param).getValuesAsQueryTokens().isEmpty();
		}
		if (param instanceof DateRangeParam) {
			return !((DateRangeParam) param).isEmpty();
		}
		// anything else (flags such as _exactTotal that fhir2 always adds to the map, null, ...) is not a filter
		return false;
	}
}
