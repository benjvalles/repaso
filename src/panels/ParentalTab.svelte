<script lang="ts">
  import { onMount } from "svelte"
  import { appState } from "../lib/app-state.svelte"
  import { formatTime } from "../lib/helpers"

  const presets = [30, 45, 60]
  let status = $derived(appState.parentalStatus)
  let permissions = $derived(appState.parentalPermissions)
  let limit = $derived(Number(appState.parentalForm.daily_limit_minutes))

  onMount(() => {
    appState.loadParental()
  })
</script>

<section class="parental-tab">
  <form class="card stack" onsubmit={(e) => appState.saveParentalConfig(e)}>
    <h3>Control parental</h3>

    <label class="toggle-row">
      <input type="checkbox" bind:checked={appState.parentalForm.enabled} />
      <span>Activar control parental</span>
    </label>

    <label>Limite diario (minutos)
      <input type="number" min="5" max="1440" bind:value={appState.parentalForm.daily_limit_minutes} />
    </label>

    <div class="preset-row">
      {#each presets as minutes (minutes)}
        <button
          class="secondary small preset"
          class:active={limit === minutes}
          type="button"
          onclick={() => appState.parentalForm.daily_limit_minutes = minutes}
        >{minutes} min</button>
      {/each}
    </div>

    <div class="row">
      <button type="submit">Guardar</button>
      <button class="secondary" type="button" onclick={() => appState.resetParentalTime()}>Reiniciar tiempo de hoy</button>
    </div>
  </form>

  {#if status}
    <section class="card">
      <h3>Estado de hoy</h3>
      <div class="status-grid">
        <div class="status-item">
          <span>Restante</span>
          <strong class:warning={status.blocked}>{formatTime(status.remaining_seconds)}</strong>
        </div>
        <div class="status-item">
          <span>Consumido</span>
          <strong>{formatTime(status.used_seconds)}</strong>
        </div>
        <div class="status-item">
          <span>Bonus</span>
          <strong>{formatTime(status.bonus_seconds)}</strong>
        </div>
        <div class="status-item">
          <span>Limite</span>
          <strong>{status.daily_limit_minutes} min</strong>
        </div>
      </div>
      <p class="state-line" class:blocked={status.blocked}>
        {#if !status.enabled}
          Control desactivado. Las apps no se bloquean.
        {:else if status.blocked}
          Tiempo agotado. Las apps estan bloqueadas hasta que se reinicie el tiempo o se gane un bonus.
        {:else}
          Control activo. Las apps dejan de estar disponibles cuando el tiempo llegue a cero.
        {/if}
      </p>
    </section>
  {/if}

  <section class="card">
    <div class="permissions-header">
      <h3>Permisos de Android</h3>
      <button class="secondary small" type="button" onclick={() => appState.loadParental()}>Actualizar</button>
    </div>

    <div class="permission-row">
      <span>Servicio de accesibilidad</span>
      <strong class:ok={permissions.accessibility} class:pending={!permissions.accessibility}>
        {permissions.accessibility ? "Concedido" : "Pendiente"}
      </strong>
      <button class="secondary small" type="button" onclick={() => appState.openParentalSettings("accessibility")}>Abrir</button>
    </div>

    <div class="permission-row">
      <span>Dibujar sobre otras apps</span>
      <strong class:ok={permissions.overlay} class:pending={!permissions.overlay}>
        {permissions.overlay ? "Concedido" : "Pendiente"}
      </strong>
      <button class="secondary small" type="button" onclick={() => appState.openParentalSettings("overlay")}>Abrir</button>
    </div>

    <div class="permission-row">
      <span>Acceso de uso</span>
      <strong class:ok={permissions.usage} class:pending={!permissions.usage}>
        {permissions.usage ? "Concedido" : "Pendiente"}
      </strong>
      <button class="secondary small" type="button" onclick={() => appState.openParentalSettings("usage")}>Abrir</button>
    </div>

    <div class="permission-row">
      <span>Ajustes restringidos (Android 13+)</span>
      <strong class:ok={permissions.restricted} class:pending={!permissions.restricted}>
        {permissions.restricted ? "Concedido" : "Pendiente"}
      </strong>
      <button class="secondary small" type="button" onclick={() => appState.openParentalSettings("restricted")}>Abrir</button>
    </div>

    <p class="hint">Si el APK se instalo manualmente en Android 13 o superior, abre la informacion de la app y elige "Permitir ajustes restringidos" antes de activar la accesibilidad.</p>
  </section>
</section>

<style>
  .parental-tab {
    display: grid;
    gap: 16px;
  }

  .toggle-row {
    display: flex;
    align-items: center;
    gap: 10px;
    font-weight: 600;
  }

  .toggle-row input {
    width: 22px;
    height: 22px;
  }

  .preset-row {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }

  .preset.active {
    outline: 2px solid #2f7d80;
  }

  .status-grid {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(120px, 1fr));
    gap: 12px;
  }

  .status-item {
    display: grid;
    gap: 4px;
    padding: 12px;
    border-radius: 14px;
    background: #eef4f8;
  }

  .status-item span {
    color: #607086;
    font-size: 0.85rem;
    font-weight: 600;
  }

  .status-item strong {
    font-size: 1.3rem;
    color: #243044;
  }

  .status-item strong.warning {
    color: #b94747;
  }

  .state-line {
    margin: 0;
    color: #334155;
  }

  .state-line.blocked {
    color: #b94747;
    font-weight: 700;
  }

  .permission-row {
    display: grid;
    grid-template-columns: 1fr auto auto;
    align-items: center;
    gap: 12px;
  }

  .permissions-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
  }

  .permissions-header h3 {
    margin: 0;
  }

  .permission-row strong.ok {
    color: #2f7d52;
  }

  .permission-row strong.pending {
    color: #b94747;
  }

  .hint {
    margin: 0;
    color: #607086;
    font-size: 0.85rem;
  }

  @media (max-width: 640px) {
    .permission-row {
      grid-template-columns: 1fr auto;
    }

    .permission-row button {
      grid-column: 1 / -1;
    }
  }
</style>
