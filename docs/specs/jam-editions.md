---
Title: JAM Editions
Status: COMPLETED
---

## Actors
- **Admin**: assembles the monthly Java Annotated Monthly (JAM) newsletter by creating editions and assigning curated resources to them.

## Preconditions
- The user is logged in with the ADMIN role.
- To add resources, at least one JAM Edition exists and at least one resource is not yet in an edition.

## UseCase Details

### Create an edition
1. The admin opens the create screen from the JAM Editions list, or from the Resources page when no editions exist.
2. The admin selects a month and year and submits.
3. The system creates the edition with status DRAFT and a generated title, e.g. "Java Annotated Monthly – January 2027".
4. The admin lands on the new edition's view page with a success message.

Failures (the form is shown again with an error and nothing is created):
- The month or year is missing or invalid.
- An edition already exists for that month and year, including when two admins submit the same month at the same time.

### List editions
1. The admin opens "JAM Editions" from the navigation menu.
2. The system lists editions, newest edition month first, 20 per page. Each entry shows title, status, resource count and created date, and links to the edition's view page.
3. If there are no editions, an empty message and a way to create one are shown.

### View an edition
1. The admin opens an edition from the list.
2. The system shows its title, status and all its resources on one page, grouped by category.
3. Within a category, the newest resources (by resource creation date) come first. Categories without resources are not shown.
4. If the edition has no resources, an empty message is shown.

Failure: an edition that does not exist gives the standard "not found" page.

### Add resources to an edition
1. On the Resources page, the admin selects individual resources, or uses Select All to select every resource on the current page.
2. The admin picks an existing edition from a list ordered newest edition month first, and submits.
3. The system adds the selected resources to that edition.
4. The admin returns to the same Resources page number, or the nearest existing page, with a message stating how many resources were added. The added resources are no longer listed.

Alternatives and failures:
- **No editions exist**: a link to the create screen is shown instead of the edition list.
- **Some selected resources are no longer available** (already in an edition, or no longer existing): the available ones are added, and the message reports both counts, e.g. "3 added, 2 skipped because they are no longer available". Skipped resources stay where they are.
- **None of the selected resources are available**: nothing is added, and the message reports that all were skipped.
- **No resource or no edition is selected**: an error is shown and nothing changes.
- **The chosen edition does not exist**: an error is shown and nothing is added.

### Remove a resource from an edition
1. On the edition's view page, the admin uses the Remove action on a resource. There is no confirmation step.
2. The system removes the resource from the edition and shows the updated edition with a success message.
3. The resource appears on the Resources page again, in its usual position.

Failure: if the resource is no longer in that edition (e.g. removed in another tab), nothing changes and an error is shown. In particular, it is not removed from any other edition it has since been added to.

## Business Rules
- There is at most one edition per month and year. Past, current and future months are all allowed.
- The edition title is generated from its month and year and cannot be entered by the admin.
- Every edition has status DRAFT in this feature.
- A resource belongs to at most one edition at a time, even with concurrent requests.
- The Resources page, including its page count, covers only resources that are not in an edition.
- Selections apply to the current page only and do not carry over to other pages.
- Adding or removing a resource does not change its status (it stays PENDING), category or other details.
- Only admins can create, list or view editions, or add and remove their resources.

## Acceptance Criteria
- [x] An admin sees a "JAM Editions" menu item that opens the edition list. Other users do not see it.
- [x] Creating an edition for January 2027 opens its view page, titled "Java Annotated Monthly – January 2027", with status DRAFT.
- [x] Creating a second edition for the same month and year shows an error on the form, and only one edition exists for that month.
- [x] Submitting the create form without a month or year shows an error and creates nothing.
- [x] An edition can be created for a past month.
- [x] The list shows title, status, resource count and created date, newest edition month first, 20 per page.
- [x] Select All selects every resource on the current page and none on other pages.
- [x] After adding selected resources to an edition, they appear in that edition, are absent from every Resources page, and the message states how many were added.
- [x] Adding every resource on the last Resources page returns the admin to the nearest existing page.
- [x] If 2 of 5 selected resources are already in another edition, 3 are added, 2 remain in their original edition, and the message reports both counts.
- [x] When two requests add the same resource to different editions at the same time, it ends up in exactly one of them.
- [x] Submitting with no resource or no edition selected shows an error and changes nothing.
- [x] Adding to an edition that does not exist shows an error and leaves the resources available.
- [x] With no editions, the Resources page links to the create screen instead of showing the edition list.
- [x] The view page groups resources by category, newest first within each group, without empty categories.
- [x] Removing a resource takes it out of the edition and returns it to the Resources page, with its status still PENDING.
- [x] Opening an edition that does not exist shows the "not found" page.
- [x] A logged-in non-admin is denied access to every edition screen and action, and an anonymous user is sent to log in.

## In Scope
- Screens to create, list and view JAM Editions, and a navigation menu item for them.
- Selecting resources on the Resources page, including Select All, and adding them to an edition.
- Hiding resources that are in an edition from the Resources page.
- Removing a resource from an edition.

## Out of scope
- Publishing or previewing editions, and any change to resource status.
- Editing or deleting editions.
- Creating an edition inline while adding resources.
- Selecting resources across multiple pages.
- Adding resources manually by URL.
- Moving a resource directly from one edition to another.
- Reordering resources or changing their category.
- Filtering or searching the Resources page.
