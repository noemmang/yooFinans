import { MatDialog } from '@angular/material/dialog';
import { of } from 'rxjs';
import { describe, expect, it, vi } from 'vitest';
import { confirmDelete } from './confirm-dialog';

// Cubre que solo se sigue adelante cuando se acepta
describe('confirmDelete', () => {
  function run(result: boolean | undefined) {
    const dialog = { open: () => ({ afterClosed: () => of(result) }) } as unknown as MatDialog;
    const accept = vi.fn();
    confirmDelete(dialog, { title: 't', message: 'm', confirm: 'c' }).subscribe(accept);
    return accept;
  }

  it('emits only when the deletion is accepted', () => {
    expect(run(true)).toHaveBeenCalledOnce();
    expect(run(false)).not.toHaveBeenCalled();
    expect(run(undefined)).not.toHaveBeenCalled();
  });
});
