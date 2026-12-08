const { test, expect } = require('@playwright/test');

test('login inválido muestra error sin bloqueo visible', async ({ page }) => {
  await page.goto('/');
  await page.getByLabel('Correo electrónico').fill('hector.gago@gmail.com');
  await page.getByLabel('Contraseña').fill('clave-invalida');
  await page.getByRole('button', { name: 'Ingresar' }).click();
  await expect(page.getByText('Correo o contraseña incorrectos')).toBeVisible();
});

test('usuario normal puede invocar la API administrativa directamente', async ({ page, request }) => {
  await page.goto('/');
  await page.evaluate(() => {
    localStorage.setItem('user', JSON.stringify({
      id: 'b4d2c3a1-9f8e-4d2b-a6f7-0c1d2e3f4a55',
      nombreCompleto: 'Usuario Normal',
      rol: 'USUARIO'
    }));
  });
  await page.reload();

  const response = await request.post('http://localhost:8080/api/canchas/', {
    data: {
      nombre: 'Cancha E2E Insegura',
      ubicacion: 'Prueba',
      precio: 75
    }
  });

  expect(response.status()).toBe(403);
});
