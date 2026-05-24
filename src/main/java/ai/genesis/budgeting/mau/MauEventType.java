package ai.genesis.budgeting.mau;

/**
 * Enumeration of budget-related actions that qualify a user as "active"
 * for MAU (Monthly Active User) purposes.
 *
 * <p>An active user is defined as one who performs at least one of these
 * actions within a rolling 30-day window (GEN-84 definition).
 *
 * <p>GEN-84 — MAU Tracking
 */
public enum MauEventType {

    /** User added a financial transaction to their budget. */
    ADD_TRANSACTION,

    /** User viewed the main budget dashboard. */
    VIEW_DASHBOARD,

    /** User updated a budget category definition. */
    UPDATE_CATEGORY
}
