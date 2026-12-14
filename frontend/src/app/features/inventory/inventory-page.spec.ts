import { MatDialog, MatDialogState } from '@angular/material/dialog';
import { ApplicationRef } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { RoutedPageTest, openRoutedPage } from '../../shared/testing/routed-page.testing';
import { openInventory, stockItem, stockPage } from './inventory.page-testing';

describe('InventoryPage', () => {
  let t: RoutedPageTest;
  const adjustUrl = `/api/inventory/${stockItem().productId}/adjustments`;

  afterEach(() => t.backend.verify());

  function rows(): string[] {
    return [...t.page().querySelectorAll('tr.mat-mdc-row')].map((row) =>
      [...row.querySelectorAll('td')].map((cell) => cell.textContent?.trim()).join(' | '),
    );
  }

  function dialog(): HTMLElement | null {
    return document.querySelector('mat-dialog-container');
  }

  function dialogInput(name: string): HTMLInputElement {
    const input = dialog()?.querySelector<HTMLInputElement>(`input[formcontrolname="${name}"]`);
    if (input === null || input === undefined) {
      throw new Error(`No input ${name} in the dialog`);
    }
    return input;
  }

  async function openDialog(type: 'Sumar' | 'Restar', quantity: string): Promise<void> {
    t.button('Ajustar el stock de Cable USB-C').click();
    await t.settle();
    [...(dialog()?.querySelectorAll<HTMLElement>('mat-radio-button') ?? [])]
      .find((radio) => radio.textContent?.includes(type))
      ?.querySelector('input')
      ?.click();
    const input = dialogInput('quantity');
    input.value = quantity;
    input.dispatchEvent(new Event('input'));
    input.dispatchEvent(new Event('blur'));
    await t.settle();
  }

  function save(): void {
    [...(dialog()?.querySelectorAll<HTMLElement>('button') ?? [])]
      .find((button) => button.textContent?.includes('Guardar ajuste'))
      ?.click();
  }

  it('shows the stock of every product, inactive ones included', async () => {
    t = await openInventory([
      stockItem(),
      stockItem({ productId: 'p-2', name: 'Teclado', sku: 'KB-1', active: false, stock: 0 }),
    ]);

    expect(rows()).toEqual([
      'Cable USB-C | USB-C-1M | Activo | 12 | Ajustar',
      'Teclado | KB-1 | Inactivo | Sin stock | Ajustar',
    ]);
    expect(t.page().querySelector('a[href="/products/p-2"]')).not.toBeNull();
  });

  it('is only for administrators', async () => {
    t = await openRoutedPage('/inventory', 'CUSTOMER');

    expect(t.router.url).toBe('/');
  });

  it('adds units and updates the row', async () => {
    t = await openInventory([stockItem()]);

    await openDialog('Sumar', '8');
    expect(dialog()?.querySelector('[data-testid="resulting-stock"]')?.textContent).toContain(
      'Quedarán 20 unidades.',
    );
    save();
    const request = await t.request(adjustUrl);
    expect(request.request.body).toEqual({ type: 'INCREASE', quantity: 8 });
    request.flush(stockItem({ stock: 20 }));
    await t.settle();

    expect(dialog()).toBeNull();
    expect(rows()).toEqual(['Cable USB-C | USB-C-1M | Activo | 20 | Ajustar']);
  });

  it('does not remove more units than the stock shown', async () => {
    t = await openInventory([stockItem()]);

    await openDialog('Restar', '13');
    save();
    await t.settle();

    t.backend.expectNone(adjustUrl);
    expect(dialog()?.textContent).toContain('Solo hay 12 unidades.');
  });

  it('shows the preview when removing every unit', async () => {
    t = await openInventory([stockItem()]);

    await openDialog('Restar', '12');

    expect(dialog()?.querySelector('[data-testid="resulting-stock"]')?.textContent).toContain(
      'Quedarán 0 unidades.',
    );
    save();
    (await t.request(adjustUrl)).flush(stockItem({ stock: 0 }));
    await t.settle();
    expect(rows()).toEqual(['Cable USB-C | USB-C-1M | Activo | Sin stock | Ajustar']);
  });

  it('cannot be closed while the adjustment is being saved', async () => {
    t = await openInventory([stockItem()]);
    await openDialog('Sumar', '8');

    save();
    const request = await t.request(adjustUrl);
    // Not `settle`: the app is not stable while the request is open (see `RoutedPageTest`).
    TestBed.inject(ApplicationRef).tick();
    const cancel = [...(dialog()?.querySelectorAll<HTMLButtonElement>('button') ?? [])].find(
      (button) => button.textContent?.includes('Cancelar'),
    );
    expect(cancel?.disabled).toBe(true);
    // The CDK recognises Esc by its key code. A dialog that accepts it starts closing at once.
    document.body.dispatchEvent(
      new KeyboardEvent('keydown', { key: 'Escape', keyCode: 27, bubbles: true }),
    );
    document.querySelector<HTMLElement>('.cdk-overlay-backdrop')?.click();
    expect(TestBed.inject(MatDialog).openDialogs.map((ref) => ref.getState())).toEqual([
      MatDialogState.OPEN,
    ]);

    request.flush(stockItem({ stock: 20 }));
    await vi.waitFor(() =>
      expect(rows()).toEqual(['Cable USB-C | USB-C-1M | Activo | 20 | Ajustar']),
    );
    expect(dialog()).toBeNull();
  });

  it('keeps the dialog open when the API refuses the adjustment', async () => {
    t = await openInventory([stockItem()]);

    await openDialog('Restar', '5');
    save();
    (await t.request(adjustUrl)).flush(
      { status: 422, detail: 'Not enough stock' },
      { status: 422, statusText: 'Unprocessable Content' },
    );
    await t.settle();

    expect(dialog()?.textContent).toContain('No hay stock suficiente');
    expect(rows()).toEqual(['Cable USB-C | USB-C-1M | Activo | 12 | Ajustar']);

    // After a refusal the dialog can be closed again.
    document.querySelector<HTMLElement>('.cdk-overlay-backdrop')?.click();
    await t.settle();
    expect(dialog()).toBeNull();
  });

  it('asks for the type and a valid quantity', async () => {
    t = await openInventory([stockItem()]);
    t.button('Ajustar el stock de Cable USB-C').click();
    await t.settle();
    const input = dialogInput('quantity');
    input.value = '0';
    input.dispatchEvent(new Event('input'));

    save();
    await t.settle();

    t.backend.expectNone(adjustUrl);
    expect(dialog()?.textContent).toContain('Elige si sumas o restas unidades.');
    expect(dialog()?.textContent).toContain('Debe ser como mínimo 1.');
  });

  it('keeps the page in the address', async () => {
    t = await openRoutedPage('/inventory?page=1&size=10', 'ADMIN');

    (await t.request('/api/inventory?page=1&size=10')).flush(
      stockPage([stockItem()], { page: 1, size: 10, totalItems: 11 }),
    );
    await t.settle();

    expect(t.page().textContent).toContain('11 – 11 de 11');
  });
});
