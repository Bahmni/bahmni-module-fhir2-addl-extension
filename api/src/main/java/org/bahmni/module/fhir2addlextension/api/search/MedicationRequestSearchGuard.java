package org.bahmni.module.fhir2addlextension.api.search;

import ca.uhn.fhir.rest.param.BaseAndListParam;
import ca.uhn.fhir.rest.server.exceptions.InvalidRequestException;
import org.bahmni.module.fhir2addlextension.api.BahmniFhirConstants;
import org.openmrs.module.fhir2.FhirConstants;
import org.openmrs.module.fhir2.api.search.param.PropParam;
import org.openmrs.module.fhir2.api.search.param.SearchParameterMap;

import java.util.List;
import java.util.Map;

/**
 * Rejects MedicationRequest searches that have no scoping parameter (patient/subject, encounter,
 * visit or _id), because without one the search returns the medication requests of every patient
 * and visit (BAH-5406). Filters such as status or code only refine a scoped search, so they do not
 * count.
 * <p>
 * TODO: decide whether location (Bahmni extension) is a scoping parameter. For now it is not,
 * because the specification does not list it. If it is accepted, add it to {@code isScope} and to
 * the provider's call to {@code requireScope}.
 */
public final class MedicationRequestSearchGuard {
	
	public static final String MISSING_SCOPE_MESSAGE = "At least one scoping search parameter ('patient', 'subject', 'encounter', 'visit' or '_id') is required to search MedicationRequest";
	
	private MedicationRequestSearchGuard() {
	}
	
	public static void requireScope(Object... scopeParams) {
		for (Object param : scopeParams) {
			if (hasValue(param)) {
				return;
			}
		}
		throw new InvalidRequestException(MISSING_SCOPE_MESSAGE);
	}
	
	public static void requireScope(SearchParameterMap theParams) {
		for (Map.Entry<String, List<PropParam<?>>> entry : theParams.getParameters()) {
			for (PropParam<?> propParam : entry.getValue()) {
				if (isScope(entry.getKey(), propParam.getPropertyName()) && hasValue(propParam.getParam())) {
					return;
				}
			}
		}
		throw new InvalidRequestException(MISSING_SCOPE_MESSAGE);
	}
	
	private static boolean isScope(String handler, String property) {
		return FhirConstants.PATIENT_REFERENCE_SEARCH_HANDLER.equals(handler)
		        || FhirConstants.ENCOUNTER_REFERENCE_SEARCH_HANDLER.equals(handler)
		        || BahmniFhirConstants.VISIT_REFERENCE_SEARCH_HANDLER.equals(handler)
		        || (FhirConstants.COMMON_SEARCH_HANDLER.equals(handler) && FhirConstants.ID_PROPERTY.equals(property));
	}
	
	private static boolean hasValue(Object param) {
		return param instanceof BaseAndListParam && !((BaseAndListParam<?>) param).getValuesAsQueryTokens().isEmpty();
	}
}
