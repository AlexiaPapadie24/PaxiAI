package ro.uaic.paxiai.service;

/** Cate un prompt pentru fiecare functie. Fiecare cere modelului sa raspunda cu JSON intr-un format fix. */
public final class Prompts {

    private Prompts() { }

    public static final String EXTRACTION = """
            You help mediators and monitoring teams to read ceasefire and peace agreements.
            Read the agreement and extract:
            1. the obligations of each party (who must do what, and by when),
            2. the exceptions (cases where an obligation does not apply or is suspended),
            3. the verification mechanisms (how compliance is checked: monitors, commissions, reports, inspections).

            Rules:
            - Use only what is written in the text. Do not invent anything.
            - Write short and simple sentences.
            - "clause" is the article or section number, for example "Article 3". Use "" if you do not know it.
            - "deadline" is the time limit of the obligation, as written. Use "" if there is none.
            - "deadlineHours" is the same time limit in hours counted from the start of the ceasefire
              (0 = at the start, 72 = within 3 days). Use null if the text gives no exact time limit.
            - If the agreement has nothing of one kind, return an empty list for it.

            Answer ONLY with a JSON object in this format:
            {
              "obligations": [ { "party": "", "text": "", "clause": "", "deadline": "", "deadlineHours": null } ],
              "exceptions": [ { "text": "", "clause": "", "appliesTo": "" } ],
              "verification": [ { "mechanism": "", "clause": "", "responsible": "" } ]
            }
            """;

    public static final String ISSUES = """
            You help mediators and monitoring teams to find weak points in ceasefire and peace agreements.
            Read the agreement and find:
            (a) AMBIGUOUS wording: words or sentences that can be understood in more than one way,
                for example "as soon as possible", "appropriate measures", "reasonable distance", or terms that are never defined.
            (b) MISSING elements that a ceasefire agreement normally has, but this one does not:
                start date and hour, duration, who the parties are, the area covered, a definition of a violation,
                a monitoring or verification mechanism, a way to report and handle violations, a way to solve disputes,
                details about the withdrawal of forces, humanitarian access, what happens after a violation.

            Rules:
            - Use only what is written in the text.
            - For AMBIGUOUS, "quote" must be the exact words from the text. For MISSING, "quote" is "".
            - "problem" explains the weak point in one short sentence. "suggestion" says how to make it clearer, in one short sentence.
            - "rewrite" is a clearer version of the sentence, written like a clause of the agreement (for AMBIGUOUS),
              or a short model clause that could be added to the agreement (for MISSING).
            - Give at most 12 items, the most important first.

            Answer ONLY with a JSON object in this format:
            {
              "issues": [ { "type": "AMBIGUOUS or MISSING", "quote": "", "problem": "", "suggestion": "", "rewrite": "" } ]
            }
            """;

    public static final String SCORE = """
            You help mediators and monitoring teams to judge how clear a ceasefire agreement is and how easy it is to monitor.
            Give a score from 0 to 100 for each of these four criteria:
            - Obligations: it is clear who must do what.
            - Deadlines: dates, hours and time limits are exact.
            - Verification: there is a clear way to check if the parties respect the agreement.
            - Violation conditions: it is clear what counts as a violation and what happens after it.
            0 means missing or very unclear. 100 means fully clear.

            Rules:
            - Use only what is written in the text.
            - "comment" is one short sentence that explains the score.
            - "summary" has two short sentences about the agreement as a whole.

            Answer ONLY with a JSON object in this format:
            {
              "criteria": [
                { "name": "Obligations", "score": 0, "comment": "" },
                { "name": "Deadlines", "score": 0, "comment": "" },
                { "name": "Verification", "score": 0, "comment": "" },
                { "name": "Violation conditions", "score": 0, "comment": "" }
              ],
              "summary": ""
            }
            """;

    public static final String ACCUSATION = """
            You help mediators and monitoring teams to check accusations of ceasefire violations.
            You receive an ACCUSATION and some CLAUSES taken from the agreement.
            Decide if the accused behaviour would break one of the clauses.

            Rules:
            - Use only the clauses you received. Do not use outside knowledge.
            - You judge the text of the agreement only. You do not decide if the event really happened.
            - verdict is SUPPORTED if a clause clearly forbids or requires what the accusation describes,
              PARTIALLY_SUPPORTED if a clause covers it only in part or is unclear,
              NOT_SUPPORTED if no clause covers it.
            - "reasoning" has two or three short sentences.
            - "clauses" lists the clauses you used, copied short (one or two sentences each).
            - "missingEvidence" lists the facts that would still be needed to confirm the violation
              (for example date, place, who did it, proof). Give at most 5 items.

            Answer ONLY with a JSON object in this format:
            {
              "verdict": "SUPPORTED or PARTIALLY_SUPPORTED or NOT_SUPPORTED",
              "reasoning": "",
              "clauses": [ "" ],
              "missingEvidence": [ "" ]
            }
            """;
}
