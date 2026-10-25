/**
 * Formats a number exactly to 2 decimal places.
 * Example: 84.949999999 -> "84.95"
 * Example: 30 -> "30.00"
 */
export function formatMoney(amount: number): string {
  if (amount == null || isNaN(amount)) return '0.00';
  return amount.toFixed(2);
}
