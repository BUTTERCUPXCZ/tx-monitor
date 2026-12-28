/** Accepts the token alone or the whole line copied from the .env file. */
export const cleanToken = (text: string) => text.trim().replace(/^(?:export\s+)?TXM_ACCESS_TOKEN\s*=\s*/, '').replace(/^["']|["']$/g, '')
