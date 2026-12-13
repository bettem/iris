import { parseAsBoolean } from 'nuqs'

export const unlockParsers = {
  reveal: parseAsBoolean.withDefault(false),
}
