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
 * Rejects searches that have no filtering parameter (BAH-5406). Without one, a
 * search with no filtering parameters returns the medication requests of every patient and visit.
 * <p>
 * Only parameters that narrow the result count as filters. {@code _include}, {@code _revinclude},
 * {@code _sort} and {@code _count} do not, so a search made up only of them is rejected too.
 * <p>
 */
public final class MedicationRequestSearchGuard {
	
	public static final String MISSING_FILTER_MESSAGE = "At least one search parameter (for example 'patient', 'encounter', 'visit' or '_id') is required to search MedicationRequest";
	
	private MedicationRequestSearchGuard() {
	}
	
	public static void requireFilter(Object... filterParams) {
		for (Object param : filterParams) {
			if (hasValue(param)) {
				return;
			}
		}
		throw new InvalidRequestException(MISSING_FILTER_MESSAGE);
	}
	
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
		return false;
	}
}
