# Step 223 Hotfix — AI rewarded ad on send

## Changed
- Removed the separate `Rewarded meal analysis` advertising block from the Calories tab.
- The rewarded ad flow now starts only when the user submits a meal request through the existing send action.
- Text keyboard submit and the send button use the same `onSend` flow.
- If the rewarded ad dialog is dismissed, the pending text and image are restored to the input instead of being lost.
- Gemini is called only after the rewarded action completes.

## Unchanged
- Hunter Scout rewarded buff.
- Gemini meal analysis and nutrition result parsing.
- Motion Training.
- RPG systems and progression.
