# BAH-5067 / BAH-5286 – Disposition Widget and Legacy Migration: Analysis

- **BAH-5067**: [Feature UI] Disposition Display Widget on Clinical Dashboard. Fix version Bahmni Standard 2.0 (due 2026-12-01). In Analysis, 2 points, Sprint 57.
- **BAH-5286**: [Migration Script] Migrate Legacy Disposition Observations to ServiceRequests. No fix version, no links, no comments. In Analysis, 2 points, Sprint 57.

The two cards are a pair. The widget reads ServiceRequests only (decision of 30 Oct, comment on BAH-5067, no dual read of Observations). The migration script is the only way legacy data reaches it.

## Contract shared by the two cards

| Widget column | ServiceRequest field | How the backend fills it today |
|---|---|---|
| Type | `code` | Disposition concept. Resolved to the `ADT Order` order type via PR #141. |
| Date | `occurrenceDateTime` | Not returned on read. `BahmniServiceRequestTranslatorImpl.java:120` returns `occurrencePeriod`. Start is `effectiveStartDate`: the scheduled date for ADT orders, the activation date otherwise. |
| Notes | `note[0].text` | `Order.commentToFulfiller` (line 149). |
| Recorded time | `authoredOn` | `dateActivated`, falling back to `dateCreated` (line 159). |
| Recorded by | `requester` | `order.getOrderer()` (line 118). |

## Gaps and risks

1. **Widget must read `occurrencePeriod.start`.** The fallback in the 5067 comment is the main path, not a fallback. Reword the card. Confirm the date column uses `scheduledDate`, not the activation date.
2. **Migration cannot use the FHIR API.** A ServiceRequest POST sets `dateActivated` to the run time, but BAH-5286 requires the original observation time. Direct SQL into `orders` (as the medication-notes script does) is the only way to preserve it. It also bypasses the duplicate-active-order guard from #141, which is wanted for old data. Write `scheduled_date` with urgency `ON_SCHEDULED_DATE`.
3. **Migrated rows must be completed.** Nothing writes `fulfillerStatus` yet (AC2 of BAH-5197, deferred). If migrated Admit orders look active, the duplicate check blocks a new Admit until a later matching bed-management encounter exists. Set `fulfillerStatus = COMPLETED` on migrated orders. "Active/completed consistent with BAH-5066" on the card is ambiguous and needs a decision.
4. **Required order columns.** `order_number`, `orderer` (a provider, not only the creator user), `care_setting`, `order_type` and `urgency`. The `ADT Order` order type is seeded by the bahmni-core liquibase changeset in PR #360, so the script depends on that release.
5. **Idempotency needs a mapping table.** `orders` has no source-observation column. Use a log table keyed by source obs UUID, as the medication-notes script does. This also gives batch-scoped rollback.
6. **Disposition note join.** Legacy stores the note as a separate "Disposition Note" obs in the same group. Join on `obs_group_id`.
7. **Duplicate-order and admission-status checks with migrated data.** This is the riskiest test item. It depends on gap 3.
8. **Open validation on 5067.** The patient-history and encounter-mode rows await Akhil's validation. Encounter mode needs ServiceRequest search by encounter. Support in `fhir2-addl-extension` is not yet checked.
9. **Dual-write decision.** The BAH-5197 card comment (13 Oct) and the project memory say dual-write. Later replies say dual read on bed management, no dual write. If the form stops writing Observations, the migration is the only source of history for old visits. Both cards should ship together.

## Suggested card edits (not yet posted)

- **BAH-5067**: change the Date column to `occurrencePeriod.start`. Add the status / `fulfillerStatus` expectation. Link BAH-5286.
- **BAH-5286**: state direct SQL and `COMPLETED` status for migrated orders. List the required order fields. Add a dependency on the #360 liquibase changeset. Add the standard script sections: backup, audit, rollback, wiki page "Database migration to FHIR". Re-estimate, since 2 points looks low.
- Add a "blocked by" link between the cards.

## Reference

Existing migration pattern: `bahmni-scripts/scripts/migrations/medication_notes_migration/` (BAH-4996). It has migrate, backup and audit scripts, a lock file, chunked batches, a migration log table and a rollback driven by that log.
