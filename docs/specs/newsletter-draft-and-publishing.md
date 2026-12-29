---
Title: Newsletter Draft and Publishing
Status: COMPLETED
---

Extends [JAM Editions](jam-editions.md).

## Actors
- **Admin**: turns a JAM Edition into a newsletter by generating a draft with AI, editing and previewing it, and publishing it.

## Preconditions
- The user is logged in with the ADMIN role.
- The JAM Edition exists.
- To generate a draft, the edition is in status DRAFT and has at least one resource.
- To publish, the edition is in status DRAFT, has at least one resource and has a saved newsletter draft.

## UseCase Details

### Generate a newsletter draft
1. On the edition's view page, the admin chooses to generate a draft.
2. The system uses AI to write a newsletter from the edition's current resources, containing:
   - the edition title;
   - a short introduction;
   - one section per category that has resources, in which each resource has a linked title and a 1–2 sentence summary;
   - a short closing note.
3. The system checks that every resource's link appears exactly once and that there are no other links.
4. The system saves the draft, remembers which resources it was generated from, and shows it to the admin with a success message.

Failures (an error is shown, any existing draft stays unchanged, and the admin can try again):
- The AI is unavailable, fails or returns nothing.
- The generated text fails the link check in step 3.
- The draft was edited, or the edition was published, while generation was running. The generated text is discarded.

### Regenerate a draft
1. The admin chooses to regenerate an existing draft.
2. The system asks for confirmation, stating that the whole draft, including manual edits, will be replaced.
3. On confirmation, the system generates a draft as described above. If the admin cancels, nothing changes.

### Edit a draft
1. The admin opens the draft, changes its Markdown text and saves.
2. The system saves the text and shows a success message.

Failures (nothing is saved, and the admin's text stays on screen with an error):
- The text is blank.
- The draft was changed or regenerated after the admin opened it.
- The edition was published after the admin opened the draft.

### See that resources have changed
1. After a draft is generated, the admin adds resources to the edition or removes them from it.
2. While the edition's resources differ from those the draft was generated from, the system shows a warning with the draft and on the edition's view page. It lists the added and the removed resources.
3. The admin can regenerate the draft, or keep it and edit it by hand.

### Preview a draft
1. The admin opens the preview of an edition that has a draft.
2. The system shows the saved draft, including manual edits, as formatted HTML, exactly as it will look once published.

Alternative: if the edition has no draft, preview is not offered.

### Publish the newsletter
1. The admin chooses to publish the edition.
2. The system asks for confirmation, stating that publishing is final. If the draft is out of date, the confirmation also lists the added and removed resources.
3. On confirmation, the edition and all its resources get status PUBLISHED, and the admin sees the published newsletter.

Alternatives and failures (nothing is published):
- The admin cancels.
- The draft or the edition's resources changed after the confirmation was opened: an error asks the admin to review the edition again.
- The edition has no draft or no resources: publishing is not offered, and a direct request is refused with an error.
- The edition is already published: an error is shown and nothing changes.

### View and download a published newsletter
1. The admin opens a published edition's newsletter.
2. The system shows it as formatted HTML, with a link to download it as a Markdown file.
3. The downloaded file contains exactly the published Markdown text.

Failure: for an edition that does not exist or is not published, the published view and download give the standard "not found" page.

## Business Rules
- An edition has at most one newsletter draft. Earlier versions are not kept.
- The link check applies only to AI output. Manual edits may add, change or remove links.
- Resource changes are found by comparing the edition's current resources with those used for the last successful generation. Adding a resource and then removing it leaves no warning. Manual edits do not clear a warning; a successful regeneration does.
- Adding or removing resources never changes the draft text.
- An out-of-date draft can be published, but only after a confirmation that lists the changes.
- Publishing is final. The text and resources of a published edition cannot be changed by any action, including requests already in progress when it was published.
- The edition and its resources become PUBLISHED together or not at all.
- Published editions are not offered when adding resources.
- No change made by another admin or in another tab is silently overwritten.
- Raw HTML in the draft is shown as plain text and never rendered or executed, in both the preview and the published view. Links with unsafe schemes, such as `javascript:`, are not clickable.
- Resource content is untrusted: instructions inside it must not be followed by the AI.
- Only admins can generate, edit, preview, publish, view or download a newsletter.

## Acceptance Criteria
- [x] Generating a draft for an edition with resources in two categories produces the title, an introduction, exactly two category sections and a closing note, with each resource linked exactly once.
- [x] An edition without resources does not offer draft generation, and a direct request is refused.
- [x] If the AI fails, an error is shown and an existing draft is unchanged.
- [x] AI output with a missing, repeated or unexpected link is rejected with an error, and an existing draft is unchanged.
- [x] Regenerating asks for confirmation. Cancelling keeps the draft; confirming replaces all of it, including manual edits.
- [x] If the draft is edited while generation is running, the edit is kept and the generated text is discarded.
- [x] A saved manual edit appears in the draft and in the preview.
- [x] Saving a blank draft shows an error and keeps the saved draft.
- [x] When two admins edit the same draft, the second save is refused with an error, and that admin's text stays on screen.
- [x] After a draft is generated, adding one resource and removing another shows a warning that lists each of them correctly.
- [x] Undoing those resource changes removes the warning, as does a successful regeneration. A manual edit does not.
- [x] Preview is offered only when a draft exists, and shows the same newsletter content and formatting as the published view.
- [x] HTML and script tags in a draft appear as plain text in the preview and the published view.
- [x] Publishing asks for confirmation, and cancelling changes nothing.
- [x] Publishing an out-of-date draft lists the added and removed resources in the confirmation, and succeeds when confirmed.
- [x] Publishing sets the edition and all its resources to PUBLISHED.
- [x] Publishing is refused if the edition has no draft or no resources, or if either changed after the confirmation was opened.
- [x] After publishing, requests to edit, regenerate, publish again, add resources or remove resources are refused and change nothing.
- [x] A published edition is not in the edition list on the Resources page.
- [x] The published newsletter is shown as HTML with a link that downloads a Markdown file containing exactly the published text.
- [x] The published view and download of an unpublished or non-existent edition show the "not found" page.
- [x] A logged-in non-admin is denied access to every newsletter screen and action, and an anonymous user is sent to log in.

## In Scope
- Generating and regenerating a newsletter draft with AI.
- Editing a draft as Markdown and previewing it as HTML.
- Warning about resources added or removed since the draft was generated.
- Publishing an edition and locking its text and resources.
- Viewing a published newsletter as HTML and downloading it as Markdown.

## Out of scope
- Sending the newsletter by email or to other channels.
- A public newsletter page.
- Unpublishing or correcting a published newsletter.
- Draft version history.
- Scheduled publishing.
- Choosing the AI's tone or prompt in the app.
- Updating only the changed resources in a draft.
