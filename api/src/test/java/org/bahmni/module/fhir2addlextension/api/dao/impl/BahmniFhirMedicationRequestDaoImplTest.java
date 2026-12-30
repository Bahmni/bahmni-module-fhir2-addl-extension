package org.bahmni.module.fhir2addlextension.api.dao.impl;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.Assert.assertThrows;
import static org.mockito.Mockito.mock;

import ca.uhn.fhir.rest.param.ReferenceAndListParam;
import ca.uhn.fhir.rest.param.ReferenceOrListParam;
import ca.uhn.fhir.rest.param.ReferenceParam;
import ca.uhn.fhir.rest.param.TokenAndListParam;
import ca.uhn.fhir.rest.param.TokenOrListParam;
import ca.uhn.fhir.rest.param.TokenParam;
import ca.uhn.fhir.rest.server.exceptions.InvalidRequestException;
import org.bahmni.module.fhir2addlextension.api.BahmniFhirConstants;
import org.bahmni.module.fhir2addlextension.api.BaseFhir2AddlContextSensitiveTest;
import org.bahmni.module.fhir2addlextension.api.TestUtils;
import org.bahmni.module.fhir2addlextension.api.search.MedicationRequestSearchGuard;
import org.junit.Before;
import org.junit.Test;
import org.openmrs.DrugOrder;
import org.openmrs.FreeTextDosingInstructions;
import org.openmrs.Order;
import org.openmrs.OrderType;
import org.openmrs.api.OrderService;
import org.openmrs.api.context.Context;
import org.openmrs.module.fhir2.FhirConstants;
import org.openmrs.module.fhir2.api.dao.FhirMedicationRequestDao;
import org.openmrs.module.fhir2.api.dao.impl.BaseDao;
import org.openmrs.module.fhir2.api.dao.impl.BaseFhirDao;
import org.openmrs.module.fhir2.api.dao.internals.BaseFhirCriteriaHolder;
import org.openmrs.module.fhir2.api.dao.internals.FhirSearchQueryHelper;
import org.openmrs.module.fhir2.api.dao.internals.OpenmrsFhirCriteriaContext;
import org.openmrs.module.fhir2.api.search.param.SearchParameterMap;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.util.ReflectionTestUtils;

import javax.persistence.criteria.Predicate;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

public class BahmniFhirMedicationRequestDaoImplTest extends BaseFhir2AddlContextSensitiveTest {
	
	private static final String DATASET = "org/bahmni/module/fhir2addlextension/api/dao/impl/BahmniFhirMedicationRequestDaoImplTest_data.xml";
	
	// drug orders of the standard OpenMRS test dataset. Concept 88 maps to SSTRM:WGT234, concept 792 to SNOMED:7345693
	// (see this test's dataset); concept 3 has no mapping.
	private static final String ORD_1 = "921de0a3-05c4-444a-be03-e01b4c4b9142"; // patient 7, enc 3 (loc 1), concept 88
	
	private static final String ORD_111 = "e1f95924-697a-11e3-bd76-0800271c1b75"; // patient 7, enc 3 (loc 1), concept 88
	
	private static final String ORD_2 = "dfca4077-493c-496b-8312-856ee5d1cc26"; // patient 2, enc 6 (loc 2), concept 792
	
	private static final String ORD_22 = "efca4077-493c-496b-8312-856ee5d1cc27"; // DISCONTINUE of ORD_2
	
	private static final String ORD_222 = "2662e6c2-697b-11e3-bd76-0800271c1b75"; // concept 792
	
	private static final String ORD_3 = "e3d621f0-a4d5-47d1-a4e1-5ace3f66d43a"; // concept 792
	
	private static final String ORD_4 = "047b7424-6f33-4357-823c-420f316bb039"; // concept 88
	
	private static final String ORD_44 = "147b7424-6f33-4357-823c-420f316bb038"; // DISCONTINUE of ORD_4
	
	private static final String ORD_444 = "9c21e407-697b-11e3-bd76-0800271c1b75"; // concept 88
	
	private static final String ORD_5 = "0c96f25c-4949-4f72-9931-d808fbc226db"; // concept 3 (unmapped)
	
	private static final String TEST_ORDER = "1c96f25c-4949-4f72-9931-d808fbc226de"; // not a drug order
	
	private static final String CONCEPT_792_UUID = "d144d24f-6913-4b63-9660-a9108c2bebef";
	
	private static final String PATIENT_7 = "5946f880-b197-400b-9caa-a3c661d23041";
	
	private static final String LOCATION_1 = "8d6c993e-c2cc-11de-8d13-0010c6dffd0f";
	
	private static final String LOCATION_2 = "9356400c-a5a2-4532-8f2b-2361b3446eb8";
	
	private static final String SSTRM = "urn:test:sstrm";
	
	private static final String SNOMED = "http://snomed.info/sct";
	
	private static final String VISIT_UUID = "visit-uuid-123";
	
	@Autowired
	private FhirMedicationRequestDao dao;
	
	@Autowired
	private OrderService orderService;
	
	private BahmniFhirMedicationRequestDaoImpl bahmniFhirMedicationRequestDao;
	
	private OpenmrsFhirCriteriaContext<DrugOrder, DrugOrder> ctx;
	
	@Before
	public void loadDataset() throws Exception {
		executeDataSet(DATASET);
	}
	
	@Before
	public void setup() {
		bahmniFhirMedicationRequestDao = new BahmniFhirMedicationRequestDaoImpl();
		org.hibernate.SessionFactory sf = mock(org.hibernate.SessionFactory.class);
		ReflectionTestUtils.setField(bahmniFhirMedicationRequestDao, BaseDao.class, "sessionFactory", sf,
		    org.hibernate.SessionFactory.class);
		ReflectionTestUtils.setField(bahmniFhirMedicationRequestDao, BaseFhirDao.class, "searchQueryHelper",
		    new FhirSearchQueryHelper(), FhirSearchQueryHelper.class);
		ReflectionTestUtils.setField(bahmniFhirMedicationRequestDao, "orderService", orderService, OrderService.class);
		ctx = TestUtils.mockCriteriaContext(DrugOrder.class);
	}
	
	private List<String> uuids(SearchParameterMap params) {
		return dao.getSearchResults(params).stream().map(DrugOrder::getUuid).collect(Collectors.toList());
	}
	
	private List<String> uuidsAllPatientsSearch(SearchParameterMap params) {
		return uuids(allPatientsSearch(params));
	}
	
	private static SearchParameterMap allPatientsSearch(SearchParameterMap params) {
		ReferenceOrListParam patients = new ReferenceOrListParam();
		Context.getPatientService().getAllPatients().forEach(p -> patients.add(new ReferenceParam(p.getUuid())));
		return params.addParameter(FhirConstants.PATIENT_REFERENCE_SEARCH_HANDLER,
		    new ReferenceAndListParam().addAnd(patients));
	}
	
	private static TokenAndListParam code(String system, String code) {
		return new TokenAndListParam().addAnd(new TokenOrListParam().add(new TokenParam(system, code)));
	}
	
	private static SearchParameterMap codeSearch(TokenAndListParam code) {
		return new SearchParameterMap().addParameter(FhirConstants.CODED_SEARCH_HANDLER, code);
	}
	
	private static ReferenceAndListParam ref(String value) {
		return new ReferenceAndListParam().addAnd(new ReferenceOrListParam().add(new ReferenceParam(value)));
	}
	
	// ---- coded search: system-only tokens (Bahmni override) ----
	
	@Test
	public void search_bySystemOnlyToken_matchesEveryOrderWhoseConceptHasAMappingInThatSystem() {
		assertThat(uuids(allPatientsSearch(codeSearch(code(SSTRM, "")))), containsInAnyOrder(ORD_1, ORD_111, ORD_4, ORD_444));
		assertThat(uuids(allPatientsSearch(codeSearch(code(SNOMED, "")))), containsInAnyOrder(ORD_2, ORD_222, ORD_3));
	}
	
	@Test
	public void search_bySystemOnlyTokenForUnmappedSystem_returnsNothing() {
		assertThat(uuids(allPatientsSearch(codeSearch(code("urn:unknown:system", "")))), empty());
	}
	
	@Test
	public void search_bySystemOnlyTokenAndPatient_neverReturnsOrdersOutsideThePatient() {
		SearchParameterMap params = codeSearch(code(SSTRM, "")).addParameter(FhirConstants.PATIENT_REFERENCE_SEARCH_HANDLER,
		    ref(PATIENT_7));
		
		assertThat(uuids(params), not(hasItem(ORD_4)));
	}
	
	@Test
	public void search_bySystemOnlyTokenOrdWithSystemAndCode_stillMatchesTheSystemAndCodeAlternative() {
		TokenAndListParam or = new TokenAndListParam().addAnd(new TokenOrListParam().add(new TokenParam(SSTRM, "")).add(
		    new TokenParam(SNOMED, "7345693")));
		
		List<String> result = uuids(allPatientsSearch(codeSearch(or)));
		
		assertThat(result, hasItem(ORD_2));
		assertThat(result, hasItem(ORD_3));
		assertThat(result, not(hasItem(ORD_5)));
	}
	
	@Test
	public void search_bySystemOnlyTokenOrdWithCodeWithoutSystem_dropsTheSystemlessAlternative() {
		TokenAndListParam or = new TokenAndListParam().addAnd(new TokenOrListParam().add(new TokenParam(SSTRM, "")).add(
		    new TokenParam(null, CONCEPT_792_UUID)));
		
		// current behaviour: once a system-only token is present, alternatives lacking a system are ignored
		assertThat(uuids(allPatientsSearch(codeSearch(or))), not(hasItem(ORD_2)));
	}
	
	// ---- coded search: delegated to the fhir2 implementation ----
	
	@Test
	public void search_bySystemAndCode_matchesOnlyOrdersWithThatMapping() {
		assertThat(uuids(allPatientsSearch(codeSearch(code(SSTRM, "WGT234")))),
		    containsInAnyOrder(ORD_1, ORD_111, ORD_4, ORD_444));
		assertThat(uuids(allPatientsSearch(codeSearch(code(SNOMED, "7345693")))), containsInAnyOrder(ORD_2, ORD_222, ORD_3));
	}
	
	@Test
	public void search_bySystemAndCodeNotInThatSystem_returnsNothing() {
		assertThat(uuids(allPatientsSearch(codeSearch(code(SNOMED, "WGT234")))), empty());
	}
	
	@Test
	public void search_byConceptUuidWithoutSystem_matchesOrdersOfThatConcept() {
		assertThat(uuids(allPatientsSearch(codeSearch(code(null, CONCEPT_792_UUID)))),
		    containsInAnyOrder(ORD_2, ORD_222, ORD_3));
	}
	
	// ---- location (Bahmni extension) ----
	
	private static SearchParameterMap locationSearch(String locationUuid) {
		return new SearchParameterMap().addParameter(BahmniFhirConstants.ORDER_LOCATION_SEARCH_HANDLER, ref(locationUuid));
	}
	
	@Test
	public void search_byLocation_returnsOrdersWhoseEncounterIsAtThatLocation() {
		assertThat(uuids(allPatientsSearch(locationSearch(LOCATION_1))), containsInAnyOrder(ORD_1, ORD_111));
		assertThat(uuids(allPatientsSearch(locationSearch(LOCATION_2))),
		    containsInAnyOrder(ORD_2, ORD_222, ORD_3, ORD_4, ORD_444, ORD_5));
	}
	
	@Test
	public void search_byUnknownLocation_returnsNothing() {
		assertThat(uuids(allPatientsSearch(locationSearch("no-such-location"))), empty());
	}
	
	@Test
	public void search_byLocationAndConcept_intersectsBothFilters() {
		SearchParameterMap params = locationSearch(LOCATION_2).addParameter(FhirConstants.CODED_SEARCH_HANDLER,
		    code(SSTRM, "WGT234"));
		
		assertThat(uuids(allPatientsSearch(params)), containsInAnyOrder(ORD_4, ORD_444));
	}
	
	// ---- searches need at least one scoping parameter: patient, encounter, visit or _id (BAH-5406) ----
	
	@Test
	public void search_withoutParameters_throwsInsteadOfReturningDrugOrdersAndNoServiceRequests() {
		assertThrows(InvalidRequestException.class, () -> uuids(new SearchParameterMap()));
	}
	
	@Test
	public void search_withoutParameters_throwsInsteadOfExcludingDiscontinuationOrders() {
		assertThrows(InvalidRequestException.class, () -> uuids(new SearchParameterMap()));
	}
	
	@Test
	public void search_withOnlyIncludes_isRejectedBecauseTheyDoNotFilter() {
		SearchParameterMap params = new SearchParameterMap();
		params.addParameter(FhirConstants.INCLUDE_SEARCH_HANDLER, new java.util.HashSet<>(java.util.Collections
		        .singleton(new ca.uhn.fhir.model.api.Include("MedicationRequest:medication"))));

		assertThrows(InvalidRequestException.class, () -> uuids(params));
	}
	
	@Test
	public void search_withFilterParameterWithoutValue_isRejected() {
		assertThrows(InvalidRequestException.class, () -> uuids(new SearchParameterMap().addParameter(
		    FhirConstants.PATIENT_REFERENCE_SEARCH_HANDLER, new ReferenceAndListParam())));
		assertThrows(InvalidRequestException.class, () -> uuids(new SearchParameterMap().addParameter(
		    BahmniFhirConstants.VISIT_REFERENCE_SEARCH_HANDLER, new ReferenceAndListParam())));
	}
	
	@Test
	public void search_withOnlyFilterParameters_isRejected() {
		// code and location refine a search, but they do not scope it to a patient, encounter, visit or _id
		assertThrows(InvalidRequestException.class, () -> uuids(codeSearch(code(SSTRM, ""))));
		assertThrows(InvalidRequestException.class, () -> uuids(locationSearch(LOCATION_1)));
	}
	
	@Test
	public void search_withFilterParametersAndAScopingParameter_isAccepted() {
		assertThat(uuids(allPatientsSearch(codeSearch(code(SSTRM, "")))), containsInAnyOrder(ORD_1, ORD_111, ORD_4, ORD_444));
		assertThat(uuids(allPatientsSearch(locationSearch(LOCATION_1))), containsInAnyOrder(ORD_1, ORD_111));
	}
	
	// ---- searches with a scoping parameter (BAH-5406) ----
	
	@Test
	public void search_byPatient_returnsOnlyThatPatientsDrugOrdersAndNoServiceRequests() {
		List<String> result = uuids(new SearchParameterMap().addParameter(FhirConstants.PATIENT_REFERENCE_SEARCH_HANDLER,
		    ref(PATIENT_7)));
		
		assertThat(result, containsInAnyOrder(ORD_1, ORD_111));
		assertThat(result, not(hasItem(TEST_ORDER)));
	}
	
	@Test
	public void search_byEncounter_isAccepted() {
		String encounterUuid = Context.getEncounterService().getEncounter(3).getUuid();
		
		List<String> result = uuids(new SearchParameterMap().addParameter(FhirConstants.ENCOUNTER_REFERENCE_SEARCH_HANDLER,
		    ref(encounterUuid)));
		
		assertThat(result, containsInAnyOrder(ORD_1, ORD_111));
	}
	
	@Test
	public void search_byVisit_isAccepted() {
		assertThat(
		    uuids(new SearchParameterMap().addParameter(BahmniFhirConstants.VISIT_REFERENCE_SEARCH_HANDLER, ref(VISIT_UUID))),
		    empty());
	}
	
	@Test
	public void search_byOrder_isAccepted() {
		TokenAndListParam id = new TokenAndListParam().addAnd(new TokenOrListParam().add(new TokenParam(ORD_1)));
		
		assertThat(
		    uuids(new SearchParameterMap().addParameter(FhirConstants.COMMON_SEARCH_HANDLER, FhirConstants.ID_PROPERTY, id)),
		    containsInAnyOrder(ORD_1));
	}
	
	// ---- searches with all patients return all drugs orders (BAH-5406) ----
	
	@Test
	public void search_acrossAllPatients_returnsAllDrugOrdersAndNoServiceRequests() {
		List<String> result = uuidsAllPatientsSearch(new SearchParameterMap());
		
		assertThat(result, containsInAnyOrder(ORD_1, ORD_111, ORD_2, ORD_222, ORD_3, ORD_4, ORD_444, ORD_5));
		assertThat(result, not(hasItem(TEST_ORDER)));
	}
	
	@Test
	public void search_excludesDiscontinuationOrders() {
		assertThat(uuidsAllPatientsSearch(new SearchParameterMap()), not(hasItem(ORD_22)));
		assertThat(uuidsAllPatientsSearch(new SearchParameterMap()), not(hasItem(ORD_44)));
	}
	
	// ---- createOrUpdate ----
	
	@Test
	public void createOrUpdate_persistsDrugOrderThroughOrderServiceAndMakesItSearchable() {
		DrugOrder order = new DrugOrder();
		order.setPatient(Context.getPatientService().getPatient(7));
		order.setEncounter(Context.getEncounterService().getEncounter(3));
		order.setOrderer(Context.getProviderService().getProvider(1));
		order.setCareSetting(Context.getOrderService().getCareSetting(1));
		order.setOrderType(Context.getOrderService().getOrderTypeByUuid(OrderType.DRUG_ORDER_TYPE_UUID));
		order.setDrug(Context.getConceptService().getDrug(2));
		order.setConcept(order.getDrug().getConcept());
		order.setUrgency(Order.Urgency.ROUTINE);
		order.setAction(Order.Action.NEW);
		order.setDateActivated(new Date(System.currentTimeMillis() - 60_000));
		order.setDosingType(FreeTextDosingInstructions.class);
		order.setDosingInstructions("one tablet daily");
		order.setQuantity(10.0);
		order.setQuantityUnits(Context.getConceptService().getConcept(51));
		order.setNumRefills(0);

		DrugOrder saved = dao.createOrUpdate(order);
		Context.flushSession();

		assertThat(saved.getOrderId(), notNullValue());
		assertThat(dao.get(saved.getUuid()).getDrug().getDrugId(), equalTo(2));
		assertThat(uuids(allPatientsSearch(locationSearch(LOCATION_1))), hasItem(saved.getUuid()));
	}
	
	@Test
	public void setupSearchParams_shouldCreateVisitJoinWhenVisitParamPresent() {
		SearchParameterMap params = new SearchParameterMap();
		params.addParameter(BahmniFhirConstants.VISIT_REFERENCE_SEARCH_HANDLER, visitParams());
		
		bahmniFhirMedicationRequestDao.setupSearchParams(ctx, params);
		
		assertThat(ctx.getJoin("e").isPresent(), is(true));
		assertThat(ctx.getJoin("v").isPresent(), is(true));
	}
	
	@Test
	public void setupSearchParams_shouldRejectEmptyVisitReferenceWhenNothingElseScopesTheSearch() {
		SearchParameterMap params = new SearchParameterMap();
		params.addParameter(BahmniFhirConstants.VISIT_REFERENCE_SEARCH_HANDLER, new ReferenceAndListParam());

		assertThrows(InvalidRequestException.class, () -> bahmniFhirMedicationRequestDao.setupSearchParams(ctx, params));

		assertThat(ctx.getJoin("v").isPresent(), is(false));
	}
	
	@Test
	public void setupSearchParams_shouldAddPredicateForVisitReference() {
		SearchParameterMap params = new SearchParameterMap();
		params.addParameter(BahmniFhirConstants.VISIT_REFERENCE_SEARCH_HANDLER, visitParams());
		
		@SuppressWarnings("unchecked")
		List<Predicate> predicatesBefore = (List<Predicate>) ReflectionTestUtils.getField(ctx, BaseFhirCriteriaHolder.class,
		    "predicates");
		int countBefore = predicatesBefore != null ? predicatesBefore.size() : 0;
		
		bahmniFhirMedicationRequestDao.setupSearchParams(ctx, params);
		
		@SuppressWarnings("unchecked")
		List<Predicate> predicatesAfter = (List<Predicate>) ReflectionTestUtils.getField(ctx, BaseFhirCriteriaHolder.class,
		    "predicates");
		assertThat(predicatesAfter, notNullValue());
		assertThat(predicatesAfter.size() > countBefore, is(true));
	}
	
	@Test
	public void setupSearchParams_shouldMatchVisitUuidWhenTypedReferenceIsUsed() {
		ReferenceAndListParam visitRef = new ReferenceAndListParam().addAnd(new ReferenceOrListParam()
		        .add(new ReferenceParam("Visit/visit-uuid-123")));
		SearchParameterMap params = new SearchParameterMap();
		params.addParameter(BahmniFhirConstants.VISIT_REFERENCE_SEARCH_HANDLER, visitRef);
		
		bahmniFhirMedicationRequestDao.setupSearchParams(ctx, params);
		
		assertThat(ctx.getJoin("v").isPresent(), is(true));
	}
	
	@Test
	public void setupSearchParams_shouldNotDuplicateAliasesWhenTheyAlreadyExist() {
		SearchParameterMap params = new SearchParameterMap();
		params.addParameter(BahmniFhirConstants.VISIT_REFERENCE_SEARCH_HANDLER, visitParams());
		
		bahmniFhirMedicationRequestDao.setupSearchParams(ctx, params);
		bahmniFhirMedicationRequestDao.setupSearchParams(ctx, params);
		
		assertThat(ctx.getJoin("v").isPresent(), is(true));
	}
	
	private ReferenceAndListParam visitParams() {
		return new ReferenceAndListParam().addAnd(new ReferenceOrListParam().add(new ReferenceParam("Visit", VISIT_UUID)));
	}
}
