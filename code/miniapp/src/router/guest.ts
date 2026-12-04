import { ENTRY_KEYS, INTERNAL_ONLY_ENTRY, ME_TARGET, entryTarget } from '@/pages/index/entries'
import { normalizeIdentity } from '@/types/identity'
import { HOME_PAGE, LOGIN_PAGE, TAB_PAGES, goPage } from './config'

export const PUBLIC_FORM_PAGE = '/pages/guide/form'
export const PUBLIC_FORMS = ENTRY_KEYS.filter(key => key !== INTERNAL_ONLY_ENTRY)
export type PublicForm = (typeof PUBLIC_FORMS)[number]
export type LoginIntent = PublicForm | 'documents' | 'history' | 'account'

const PUBLIC_PAGES = [...TAB_PAGES, LOGIN_PAGE, PUBLIC_FORM_PAGE, ME_TARGET.agreement, ME_TARGET.privacy]

export function isPublicPage(path: string): boolean {
  const route = `/${path.split('?')[0].replace(/^\//, '')}`
  return route === '/' || PUBLIC_PAGES.includes(route)
}

export function publicForm(raw: unknown): PublicForm | undefined {
  return PUBLIC_FORMS.find(key => key === raw)
}

export function loginIntent(raw: unknown): LoginIntent | undefined {
  if (raw === 'documents' || raw === 'history' || raw === 'account') {
    return raw
  }
  return publicForm(raw)
}

export function openLogin(intent: LoginIntent): void {
  goPage(`${LOGIN_PAGE}?intent=${intent}`)
}

export function loginDestination(intent: LoginIntent | undefined, identity: unknown): string {
  if (!normalizeIdentity(identity)) {
    return HOME_PAGE
  }
  if (intent === 'documents') return '/pages/doc/index'
  if (intent === 'history') return ME_TARGET.history
  if (intent === 'account') return '/pages/me/index'
  return entryTarget(identity, intent ?? '') ?? HOME_PAGE
}
