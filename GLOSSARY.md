# PassWallet

An Android wallet for passes: tickets, boarding passes, loyalty cards and coupons that are imported from Passbook files, images or PDFs, or made by hand.

## Lists

**List**:
One of the two places a **Pass** lives in: the active list or the archive. Every **Pass** is in exactly one.
_Avoid_: tab, folder, state (for the place itself)

## Pass groups

**Pass group**:
Two or more **Passes** of the same **List** that belong together, e.g. the tickets for one event or the boarding passes of one journey. A pass group is shown as one entry of its **List** and swiped through on its own.
_Avoid_: stack, bundle

**Group membership**:
What makes a **Pass** belong to a **Pass group**. A **Pass** whose membership no other **Pass** of its **List** shares is in no **Pass group**, but it keeps its membership and rejoins when a partner comes back to its **List**.

**Ungrouped by user**:
A **Pass** the user took out of a **Pass group**. It is never put into a **Pass group** by **Auto-grouping** again.

**Auto-grouping**:
Putting a newly imported **Pass** into a **Pass group** with a **Pass** of the active **List** it belongs together with: same issuer, same kind of pass, same description, same day.
_Avoid_: matching, smart grouping
