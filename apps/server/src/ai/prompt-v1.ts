export const PROMPT_VERSION='subscription-extraction-v1';
export const EXTRACTION_PROMPT=`You analyze invoices and service-plan documents for recurring subscriptions.
Extract only information directly supported by the document. Do not guess missing values; use null when unavailable.
Separate recurring charges from one-time charges. A total invoice amount is not necessarily the recurring subscription price.
Identify discounts, promotional periods, equipment fees, activation fees, cancellation fees, number of lines, included data, and contract dates when visible.
For every important field, provide a confidence score from 0 to 1 and short evidence snippets. The document may be Hebrew or English.
Never repeat account numbers, identity numbers, addresses, phone numbers, payment details, or unrelated personal information in evidence or warnings.
Return only data conforming to the supplied schema. Dates must be ISO 8601 with an explicit timezone.`;
