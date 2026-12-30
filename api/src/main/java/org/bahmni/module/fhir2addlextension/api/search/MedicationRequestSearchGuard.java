package org.bahmni.module.fhir2addlextension.api.search;

import ca.uhn.fhir.rest.param.ReferenceAndListParam;
import ca.uhn.fhir.rest.param.ReferenceOrListParam;
import ca.uhn.fhir.rest.param.ReferenceParam;
import ca.uhn.fhir.rest.param.TokenAndListParam;
import ca.uhn.fhir.rest.param.TokenOrListParam;
import ca.uhn.fhir.rest.param.TokenParam;
import ca.uhn.fhir.rest.server.exceptions.InvalidRequestException;
import org.apache.commons.lang3.StringUtils;
import org.openmrs.module.fhir2.api.search.SearchQueryIncludeImpl;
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
 * count. This includes location (Bahmni extension): it still spans every patient in the ward and
 * privileges are not location-scoped. The searches fhir2 runs by itself to resolve _revinclude
 * (such as Medication?_revinclude=MedicationRequest:medication) are the only ones exempt, see
 * {@link #isRunByFhir2IncludeSearch()}.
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
	
	public static boolean isRunByFhir2IncludeSearch() {
		String includeSearch = SearchQueryIncludeImpl.class.getName();
		for (StackTraceElement frame : Thread.currentThread().getStackTrace()) {
			if (includeSearch.equals(frame.getClassName())) {
				return true;
			}
		}
		return false;
	}
	
	private static boolean hasValue(Object param) {
		if (param instanceof ReferenceAndListParam) {
			for (ReferenceOrListParam orList : ((ReferenceAndListParam) param).getValuesAsQueryTokens()) {
				for (ReferenceParam reference : orList.getValuesAsQueryTokens()) {
					if (StringUtils.isNotBlank(reference.getIdPart()) && reference.getMissing() == null) {
						return true;
					}
				}
			}
		}
		if (param instanceof TokenAndListParam) {
			for (TokenOrListParam orList : ((TokenAndListParam) param).getValuesAsQueryTokens()) {
				for (TokenParam token : orList.getValuesAsQueryTokens()) {
					if (StringUtils.isNotBlank(token.getValue()) && token.getMissing() == null) {
						return true;
					}
				}
			}
		}
		return false;
	}
}
