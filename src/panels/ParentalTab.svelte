<script lang="ts">
  import { onMount } from "svelte"
  import { appState } from "../lib/app-state.svelte"
  import { formatTime } from "../lib/helpers"

  const presets = [30, 45, 60]
  let status = $derived(appState.parentalStatus)
  let permissions = $derived(appState.parentalPermissions)
  let limit = $derived(Number(appState.parentalForm.daily_limit_minutes))
  let completedRequired = $derived(
    Number(permissions.accessibility) + Number(permissions.overlay)
  )
  let requiredReady = $derived(permissions.accessibility && permissions.overlay)

  onMount(() => {
    appState.loadParental()
    const refreshPermissions = () => {
      if (document.visibilityState === "visible") {
        appState.loadParentalPermissions()
        if (!appState.parentalStatus) {
          appState.loadParentalStatus()
        }
      }
    }
    const refreshAll = () => {
      if (document.visibilityState === "visible") {
        appState.loadParentalPermissions()
        appState.loadParentalStatus()
      }
    }
    const timer = setInterval(refreshPermissions, 2000)
    document.addEventListener("visibilitychange", refreshAll)
    window.addEventListener("focus", refreshAll)
    return () => {
      clearInterval(timer)
      document.removeEventListener("visibilitychange", refreshAll)
      window.removeEventListener("focus", refreshAll)
    }
  })
</script>

<section class="parental-tab">
  <section class="card wizard-card">
    <div class="wizard-head">
      <div>
        <h3>Configuracion de permisos</h3>
        <p class="wizard-summary" class:ready={requiredReady}>
          {#if requiredReady && permissions.usage}
            Todo listo: los 3 permisos estan concedidos.
          {:else if requiredReady}
            Permisos obligatorios listos. El acceso de uso es opcional.
          {:else}
            {completedRequired} de 2 permisos obligatorios concedidos.
          {/if}
        </p>
      </div>
      <button class="secondary small" type="button" onclick={() => appState.loadParentalPermissions()}>Actualizar</button>
    </div>

    {#if status?.enabled && !requiredReady}
      <p class="alert error">El control esta activado, pero sin estos permisos no bloqueara apps.</p>
    {/if}

    <div class="wizard-steps">
      <div class="wizard-step" class:done={permissions.restricted}>
        <span class="step-number">1</span>
        <div class="step-info">
          <strong>Ajustes restringidos <span class="optional">(Android 13+)</span></strong>
          <span>Solo si Android no te deja activar la accesibilidad. En la info de la app: menu de tres puntos > Permitir ajustes restringidos.</span>
        </div>
        <span class="step-status" class:ok={permissions.restricted} class:pending={!permissions.restricted}>
          {permissions.restricted ? "Concedido" : "Revisar"}
        </span>
        <button class="secondary small" type="button" onclick={() => appState.openParentalSettings("restricted")}>Abrir</button>
      </div>

      <div class="wizard-step" class:done={permissions.accessibility}>
        <span class="step-number">2</span>
        <div class="step-info">
          <strong>Accesibilidad</strong>
          <span>Mide el uso de las apps y muestra el bloqueo. Busca "Control parental de Mates" en la lista.</span>
        </div>
        <span class="step-status" class:ok={permissions.accessibility} class:pending={!permissions.accessibility}>
          {permissions.accessibility ? "Concedido" : "Pendiente"}
        </span>
        <button class="secondary small" type="button" onclick={() => appState.openParentalSettings("accessibility")}>Abrir</button>
      </div>

      <div class="wizard-step" class:done={permissions.overlay}>
        <span class="step-number">3</span>
        <div class="step-info">
          <strong>Dibujar sobre otras apps</strong>
          <span>Permite mostrar la pantalla de bloqueo sobre otras apps.</span>
        </div>
        <span class="step-status" class:ok={permissions.overlay} class:pending={!permissions.overlay}>
          {permissions.overlay ? "Concedido" : "Pendiente"}
        </span>
        <button class="secondary small" type="button" onclick={() => appState.openParentalSettings("overlay")}>Abrir</button>
      </div>

      <div class="wizard-step" class:done={permissions.usage}>
        <span class="step-number">4</span>
        <div class="step-info">
          <strong>Acceso de uso <span class="optional">(recomendado)</span></strong>
          <span>Ayuda a detectar la app en primer plano si Android no lo indica. Busca Mates en la lista.</span>
        </div>
        <span class="step-status" class:ok={permissions.usage} class:optional={!permissions.usage}>
          {permissions.usage ? "Concedido" : "Opcional"}
        </span>
        <button class="secondary small" type="button" onclick={() => appState.openParentalSettings("usage")}>Abrir</button>
      </div>
    </div>

    <p class="hint">Después de cambiar un permiso, vuelve a Mates. El estado se actualiza automáticamente.</p>
  </section>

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

    <p class="hint">El control y el límite se aplican al pulsar Guardar.</p>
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
</section>

<style>
  .parental-tab {
    display: grid;
    gap: 16px;
  }

  .wizard-head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 12px;
  }

  .wizard-head h3 {
    margin: 0;
  }

  .wizard-summary {
    margin: 6px 0 0;
    color: #607086;
    font-size: 0.9rem;
  }

  .wizard-summary.ready {
    color: #2f7d52;
    font-weight: 700;
  }

  .wizard-steps {
    display: grid;
    gap: 10px;
  }

  .wizard-step {
    display: grid;
    grid-template-columns: 32px 1fr auto auto;
    align-items: center;
    gap: 12px;
    padding: 12px;
    border: 1px solid #e2e8f0;
    border-radius: 14px;
    background: #f8fafc;
  }

  .wizard-step.done {
    border-color: #b7e1c1;
    background: #eef8f0;
  }

  .step-number {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 28px;
    height: 28px;
    border-radius: 50%;
    background: #e6eef5;
    color: #243044;
    font-weight: 700;
  }

  .wizard-step.done .step-number {
    background: #2f7d52;
    color: #ffffff;
  }

  .step-info {
    display: grid;
    gap: 2px;
  }

  .step-info span {
    color: #607086;
    font-size: 0.85rem;
  }

  .optional {
    color: #607086;
    font-weight: 400;
  }

  .step-status {
    font-size: 0.85rem;
    font-weight: 700;
    white-space: nowrap;
  }

  .step-status.ok {
    color: #2f7d52;
  }

  .step-status.pending {
    color: #b94747;
  }

  .step-status.optional {
    color: #607086;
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

  .hint {
    margin: 0;
    color: #607086;
    font-size: 0.85rem;
  }

  @media (max-width: 640px) {
    .wizard-head {
      flex-direction: column;
      align-items: stretch;
    }

    .wizard-head button {
      align-self: flex-end;
    }

    .wizard-step {
      grid-template-columns: 32px 1fr auto;
    }

    .wizard-step button {
      grid-column: 1 / -1;
    }
  }
</style>
