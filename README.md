# MetaDay 2.0.0 (com.metaday.app)

Abrir a pasta no Android Studio (Koala ou mais novo) -> aguardar o Gradle sincronizar -> Build > Build APK(s).
Ou, com o wrapper gerado pelo Android Studio: ./gradlew assembleDebug

## Implementado neste código
- Hoje (saudação por horário, relógio, progresso, foco do dia, metas, água com +250/+500/+750/+1L e desfazer)
- Metas: criar, editar, excluir, ativar/desativar, subir posição, pilar, tipo, objetivo, lembrete HH:mm
- Reset diário automático (progresso é gravado por data; a data é revalidada a cada minuto e ao abrir)
- Histórico por dia com média e detalhes ao tocar
- Notificações nativas: canal, AlarmManager exato (com fallback), BootReceiver (reinício, mudança de hora/fuso),
  lembrete por meta (pula se já concluída) e resumo 20:00 ("Você ainda tem N metas pendentes")
- Widget minimalista; Room offline, sem login

## Ainda NÃO implementado (próximas etapas)
Strava (OAuth), Google Calendar, Nutrição por IA (precisa de backend com chave), assistente em linguagem natural,
timer de foco, streaks, dinheiro, sono, backup JSON, dias da semana/som/vibração por lembrete na interface,
ícone de launcher próprio.
