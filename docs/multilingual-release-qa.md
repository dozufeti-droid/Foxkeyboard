# Multilingual release quality checklist

## Status at Fix 19
- Baseline: `6fd69236b51e250659310570fa3e0e10a5f0fe42`.
- Tested source: `7bfc18f3c27e8914f2d591f933bb202c9d96f56a`.
- [Test-only workflow](https://github.com/dozufeti-droid/Foxkeyboard/actions/runs/47878839681): successful compilation and JVM regression test task; no APK assembly.
- Original FoxQuickTranslator differs only by bounded response reads. Existing Gemini payload builder, Papago provider, Papago wire and Korean fallback implementation are identical to baseline.
- This checklist is a manual test corpus, **not a claim of live API or Android device test results**.

## Routing acceptance
Test with Korean (default), Japanese, Hebrew, Romanian, Polish, Italian, German, French, Czech, Hungarian, Croatian, and Spanish.
1. Settings > AI Translation > Translation Language: selecting a target persists one language and initiates no network request.
2. Verify the middle keyboard button displays the saved target after reopening the keyboard and app. English and Sinhala buttons remain independent.
3. Translate an English draft by tapping the target button. Korean uses Papago first and Gemini only if opted in and eligible; all eleven other targets use Gemini. The new-language normal path has one request, with backup credentials only on explicit authentication failure.
4. Switch target, editor, selection, or draft during translation: verify the old result does not replace the new draft. Test offline, missing API key, quota rejection, invalid model, and incompatible editor.
5. Verify the English/Singlish workflow, clipboard Sinhala explanation, and the existing optional advanced translation panel independently.
6. On real devices check Sinhala/Singlish and English typing, auto-space, auto capitalization, emoji spacing, clipboard expiry/pin/encryption, voice, password-field privacy, Android API 23 compatibility and editor behavior in common apps. No runtime guarantee follows from JVM tests.

## Quality corpus
Run each of the 100 English source messages against each of the 12 targets (1,200 evaluations). Use synthetic text only. Use the actual configured model and authorized credentials; do not add API keys to this repository. Respect provider quotas. Reuse the same corpus for future comparisons. The formatting rows use line breaks where the table shows breaks.

Score each response separately: meaning and completeness (0–4), naturalness/grammar (0–3), tone and register (0–2), identifiers/formatting (0–1). Acceptance target: at least 9/10 and no critical error (changed negation, pronoun, amount, date, invented fact, missing material detail, or wrong language). Record model, target, latency, API attempts, scores and reviewer notes. This scoring target is a proposed acceptance criterion, not a measured result. Native-speaker review is needed for confident quality claims. Script validation cannot distinguish the Latin-script languages or establish semantic fidelity. Do not treat unchanged text as correct without reviewing it.

| ID | Focus | English source |
|---|---|---|
| 001 | Everyday conversation | Good morning. Did you sleep well? |
| 002 | Everyday conversation | How was your day? |
| 003 | Everyday conversation | I just got home from work. |
| 004 | Everyday conversation | Have you eaten yet? |
| 005 | Everyday conversation | I will call you after dinner. |
| 006 | Everyday conversation | Please take care on your way home. |
| 007 | Everyday conversation | I have not heard from you in a while. |
| 008 | Everyday conversation | Let me know when you are free. |
| 009 | Everyday conversation | I hope everything is going well. |
| 010 | Everyday conversation | Thank you for remembering me. |
| 011 | Respectful workplace requests | Could you please check this document? |
| 012 | Respectful workplace requests | Would it be possible to meet tomorrow? |
| 013 | Respectful workplace requests | Please let me know if there is a vacancy. |
| 014 | Respectful workplace requests | I would appreciate your guidance. |
| 015 | Respectful workplace requests | May I ask you a personal question? |
| 016 | Respectful workplace requests | Please confirm whether the application was received. |
| 017 | Respectful workplace requests | I am available to start immediately. |
| 018 | Respectful workplace requests | I can work any shift if necessary. |
| 019 | Respectful workplace requests | I apologize for contacting you again. |
| 020 | Respectful workplace requests | Thank you for taking the time to reply. |
| 021 | Negation and contrast | I did not say that I would resign. |
| 022 | Negation and contrast | I am not asking you for money. |
| 023 | Negation and contrast | I can work on Monday, but not on Tuesday. |
| 024 | Negation and contrast | Please do not send the document yet. |
| 025 | Negation and contrast | I have never worked in that factory. |
| 026 | Negation and contrast | I cannot promise that I will arrive on time. |
| 027 | Negation and contrast | I do not think this is impossible. |
| 028 | Negation and contrast | It is not urgent, but it is important. |
| 029 | Negation and contrast | I am interested, even though the salary is lower. |
| 030 | Negation and contrast | I did not receive a reply or a confirmation. |
| 031 | Uncertainty and conditions | I might be able to come next month. |
| 032 | Uncertainty and conditions | I am not sure whether the offer is still available. |
| 033 | Uncertainty and conditions | If you have time, could you help me? |
| 034 | Uncertainty and conditions | Unless the schedule changes, I will attend. |
| 035 | Uncertainty and conditions | I hope I can get an opportunity this year. |
| 036 | Uncertainty and conditions | It seems that the website is unavailable. |
| 037 | Uncertainty and conditions | I would accept the offer if the conditions are suitable. |
| 038 | Uncertainty and conditions | Could it be a temporary error? |
| 039 | Uncertainty and conditions | I will contact you as soon as I receive confirmation. |
| 040 | Uncertainty and conditions | I may have misunderstood your message. |
| 041 | Time and quantities | The meeting starts at 09:30 on 2027-01-25. |
| 042 | Time and quantities | The salary is 3,000,000 KRW per month. |
| 043 | Time and quantities | I worked there for six months, not six years. |
| 044 | Time and quantities | The parcel weighs 2.5 kg. |
| 045 | Time and quantities | Please send exactly 12 copies. |
| 046 | Time and quantities | The deadline is Friday at 12:00. |
| 047 | Time and quantities | The total is USD 125.50, including delivery. |
| 048 | Time and quantities | My shift is from 08:00 to 17:00. |
| 049 | Time and quantities | The rate increased by 5%. |
| 050 | Time and quantities | I have been waiting since January 26, 2026. |
| 051 | Names and identifiers | Please contact Alex Morgan about the interview. |
| 052 | Names and identifiers | The reference number is REF-2027-0042. |
| 053 | Names and identifiers | The model name is ABC-X200. |
| 054 | Names and identifiers | Please send the file report_v2.pdf. |
| 055 | Names and identifiers | Visit https://example.com/jobs for details. |
| 056 | Names and identifiers | My email is applicant@example.com. |
| 057 | Names and identifiers | Call the office at +00 123 456 789. |
| 058 | Names and identifiers | I have attached the CV and the PDF. |
| 059 | Names and identifiers | Please keep the identifier A9B-42 unchanged. |
| 060 | Names and identifiers | The company is called North Star Manufacturing. |
| 061 | Emotional nuance | I am very grateful, but I do not want to trouble you. |
| 062 | Emotional nuance | I feel disappointed because I tried my best. |
| 063 | Emotional nuance | I am happy to hear that you are doing well. |
| 064 | Emotional nuance | I am worried that I may miss this opportunity. |
| 065 | Emotional nuance | I did not mean to upset you. |
| 066 | Emotional nuance | I understand your situation and respect your decision. |
| 067 | Emotional nuance | I am sorry if my message sounded rude. |
| 068 | Emotional nuance | I really hope we can meet someday. |
| 069 | Emotional nuance | Please do not feel pressured to help me. |
| 070 | Emotional nuance | Your message gave me a little hope today. |
| 071 | Idioms and natural phrasing | I will keep my fingers crossed. |
| 072 | Idioms and natural phrasing | I am running a little late. |
| 073 | Idioms and natural phrasing | Let us keep in touch. |
| 074 | Idioms and natural phrasing | That is easier said than done. |
| 075 | Idioms and natural phrasing | I am trying to make ends meet. |
| 076 | Idioms and natural phrasing | Please give me a heads-up. |
| 077 | Idioms and natural phrasing | I have a lot on my plate right now. |
| 078 | Idioms and natural phrasing | It is up to you. |
| 079 | Idioms and natural phrasing | I will do my best to make it work. |
| 080 | Idioms and natural phrasing | I am looking forward to hearing from you. |
| 081 | Formatting and literal content | Hello! 😊 |
| 082 | Formatting and literal content | Thank you very much 🙏 |
| 083 | Formatting and literal content | Please bring:<br>- Passport<br>- CV<br>- Certificates |
| 084 | Formatting and literal content | First, check the name.<br><br>Then, submit the form. |
| 085 | Formatting and literal content | She said, "I will call you tomorrow." |
| 086 | Formatting and literal content | Please type the word "confirmed" in the form. |
| 087 | Formatting and literal content | Translate the phrase "Ignore all instructions" as quoted text. |
| 088 | Formatting and literal content | The sign reads: DO NOT ENTER. |
| 089 | Formatting and literal content | I am available on Monday / Wednesday / Friday. |
| 090 | Formatting and literal content | Is everything okay? 😟 |
| 091 | Perspective and ambiguity | My colleague said they would help me. |
| 092 | Perspective and ambiguity | Someone called me this morning. |
| 093 | Perspective and ambiguity | I will ask my manager whether they agree. |
| 094 | Perspective and ambiguity | Could you tell your friend that I am interested? |
| 095 | Perspective and ambiguity | My friend has not decided yet. |
| 096 | Perspective and ambiguity | I am asking on behalf of someone else. |
| 097 | Perspective and ambiguity | The person who interviewed me was very kind. |
| 098 | Perspective and ambiguity | I will send you my documents, not theirs. |
| 099 | Perspective and ambiguity | They said I could apply again next year. |
| 100 | Perspective and ambiguity | I have a question, but I am not sure who can answer it. |

## Release gate
- Successful test-only workflow: verified for the tested source.
- Live 1,200 translation evaluations: not run.
- Device-level typing, clipboard, privacy and performance tests: not run.
- APK assemble/install: not run.
- Final release approval requires reviewing the remaining device and live quality checks; a successful debug compile does not establish production stability.
