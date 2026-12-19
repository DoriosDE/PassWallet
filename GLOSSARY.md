# PassWallet

An Android wallet for passes: tickets, boarding passes, loyalty cards and coupons that are imported from Passbook files, images or PDFs, or made by hand.

## Passes

**Category**:
What kind of pass a **Pass** is: boarding pass, event ticket, store card, coupon, generic. Chosen by its issuer or by the user.
_Avoid_: type, pass type

**Credential**:
A **Pass** that proves who its holder is, such as a membership card or an ID, recognised from its content and shown like an ID card, in any **Category** but boarding pass.
_Avoid_: visual type, ID pass

**Legacy store card**:
A **Pass** of an old store-card layout (e.g. Renfe cards), recognised from its content and shown with its logo and fields placed like the printed card. A **Credential** is never a legacy store card.
_Avoid_: store-card-like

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
